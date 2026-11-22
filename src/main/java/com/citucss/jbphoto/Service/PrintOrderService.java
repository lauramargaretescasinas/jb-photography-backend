package com.citucss.jbphoto.Service;

import com.citucss.jbphoto.Dto.PrintOrderAdminResponse;
import com.citucss.jbphoto.Dto.PrintOrderRequest;
import com.citucss.jbphoto.Dto.PrintOrderTrackResponse;
import com.citucss.jbphoto.Entity.Admin;
import com.citucss.jbphoto.Entity.PrintMaterial;
import com.citucss.jbphoto.Entity.PrintOrder;
import com.citucss.jbphoto.Enums.PrintOrderStatus;
import com.citucss.jbphoto.Enums.PrintType;
import com.citucss.jbphoto.Exceptions.ApiException;
import com.citucss.jbphoto.Repository.AdminRepository;
import com.citucss.jbphoto.Repository.PrintMaterialRepository;
import com.citucss.jbphoto.Repository.PrintOrderRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class PrintOrderService {

    public record ArtworkFile(Resource resource, MediaType mediaType) {}

    private static final Pattern PHONE = Pattern.compile("^[0-9+\\-\\s()]{7,20}$");
    private static final long MAX_FILE_BYTES = 10L * 1024 * 1024;
    private static final byte[] PNG_SIG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};

    private final PrintOrderRepository orderRepo;
    private final PrintMaterialRepository materialRepo;
    private final AdminRepository adminRepo;
    private final PrintMaterialService materialService;
    private final Path uploadDir;

    public PrintOrderService(PrintOrderRepository orderRepo,
                             PrintMaterialRepository materialRepo,
                             AdminRepository adminRepo,
                             PrintMaterialService materialService,
                             @Value("${app.upload-dir:uploads/artwork}") String uploadDir) {
        this.orderRepo = orderRepo;
        this.materialRepo = materialRepo;
        this.adminRepo = adminRepo;
        this.materialService = materialService;
        this.uploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    // O3 M1 T1: submit a print order with artwork
    @Transactional
    public PrintOrderTrackResponse submit(PrintOrderRequest req, MultipartFile artwork) {
        String name = req.clientName() == null ? "" : req.clientName().trim();
        if (name.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Client name is required.");
        }
        if (name.length() > 100) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Client name is too long.");
        }
        String phone = req.contactNumber() == null ? "" : req.contactNumber().trim();
        if (phone.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Contact number is required.");
        }
        if (!PHONE.matcher(phone).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Enter a valid contact number.");
        }
        String notes = req.specialInstructions() == null ? null : req.specialInstructions().trim();
        if (notes != null && notes.isEmpty()) {
            notes = null;
        }
        if (notes != null && notes.length() > 1000) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Special instructions are too long.");
        }
        if (req.materialId() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Material is required.");
        }

        String ext = detectExtension(artwork);

        // Lock the material row so concurrent orders cannot oversell mug stock
        PrintMaterial material = materialRepo.findByIdForUpdate(req.materialId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Print material not found."));

        // Rejects out-of-range sizes and quantities above stock
        PrintMaterialService.Pricing pricing =
                materialService.price(material, req.widthFt(), req.heightFt(), req.quantity());

        boolean mug = material.getPrintType() == PrintType.MUG;
        if (mug) {
            material.setStockQuantity(material.getStockQuantity() - req.quantity());
        }

        String storedName = storeArtwork(artwork, ext);
        try {
            PrintOrder order = new PrintOrder();
            order.setReferenceCode(ReferenceCodeUtil.temp());
            order.setClientName(name);
            order.setContactNumber(phone);
            order.setMaterial(material);
            order.setWidthFt(mug ? null : req.widthFt().setScale(2, RoundingMode.HALF_UP));
            order.setHeightFt(mug ? null : req.heightFt().setScale(2, RoundingMode.HALF_UP));
            order.setQuantity(req.quantity());
            order.setUnitPrice(pricing.rate());
            order.setTotalPrice(pricing.totalPrice());
            order.setSpecialInstructions(notes);
            order.setArtworkPath(storedName);
            order.setStatus(PrintOrderStatus.RECEIVED);
            order.setOrderedAt(LocalDateTime.now(TimeSlotService.ZONE));

            order = orderRepo.save(order);
            order.setReferenceCode(ReferenceCodeUtil.format("PO", order.getPrintOrderId()));
            return toTrackResponse(order);
        } catch (RuntimeException e) {
            deleteQuietly(storedName);
            throw e;
        }
    }

    // O3 M1 T2: track by reference code
    @Transactional(readOnly = true)
    public PrintOrderTrackResponse track(String referenceCode) {
        return toTrackResponse(findByCode(referenceCode));
    }

    // ---------- Admin side ----------

    @Transactional(readOnly = true)
    public List<PrintOrderAdminResponse> list(PrintOrderStatus status) {
        List<PrintOrder> orders = (status == null)
                ? orderRepo.findAllByOrderByOrderedAtDesc()
                : orderRepo.findByStatusOrderByOrderedAtDesc(status);
        return orders.stream().map(this::toAdminResponse).toList();
    }

    @Transactional(readOnly = true)
    public PrintOrderAdminResponse get(String referenceCode) {
        return toAdminResponse(findByCode(referenceCode));
    }

    // O3 M2 T2: advance status one step at a time
    @Transactional
    public PrintOrderAdminResponse updateStatus(String referenceCode, PrintOrderStatus target, Integer adminId) {
        if (adminId == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Admin login required.");
        }
        if (target == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Target status is required.");
        }
        Admin admin = adminRepo.findById(adminId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Admin session is invalid."));

        PrintOrder order = orderRepo.findByReferenceCodeForUpdate(normalize(referenceCode))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
                        "Print order not found. Please check the reference code."));

        PrintOrderStatus[] flow = PrintOrderStatus.values();
        PrintOrderStatus current = order.getStatus();
        if (current.ordinal() == flow.length - 1) {
            throw new ApiException(HttpStatus.CONFLICT, "This order is already Completed and cannot be changed.");
        }
        if (target != flow[current.ordinal() + 1]) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status change from " + current + " to "
                    + target + ". Status must follow RECEIVED -> IN_PRODUCTION -> READY_FOR_PICKUP -> COMPLETED "
                    + "and steps cannot be skipped.");
        }

        order.setStatus(target);
        order.setProcessedBy(admin);
        return toAdminResponse(order);
    }

    @Transactional(readOnly = true)
    public ArtworkFile getArtwork(String referenceCode) {
        PrintOrder order = findByCode(referenceCode);
        String file = order.getArtworkPath();
        Path path = uploadDir.resolve(file).normalize();
        if (!path.startsWith(uploadDir) || !Files.isReadable(path)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Artwork file not found.");
        }
        MediaType type = file.endsWith(".png") ? MediaType.IMAGE_PNG
                : file.endsWith(".pdf") ? MediaType.APPLICATION_PDF
                : MediaType.IMAGE_JPEG;
        return new ArtworkFile(new FileSystemResource(path), type);
    }

    // ---------- file handling ----------

    // Checks size and the real file signature (not the client-supplied name or content type)
    private String detectExtension(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Artwork file is required.");
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Artwork file is too large (maximum 10 MB).");
        }
        byte[] head = new byte[8];
        int read;
        try (InputStream in = file.getInputStream()) {
            read = in.readNBytes(head, 0, head.length);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The artwork file could not be read.");
        }
        if (read >= 8 && Arrays.equals(head, PNG_SIG)) {
            return "png";
        }
        if (read >= 3 && head[0] == (byte) 0xFF && head[1] == (byte) 0xD8 && head[2] == (byte) 0xFF) {
            return "jpg";
        }
        if (read >= 4 && head[0] == '%' && head[1] == 'P' && head[2] == 'D' && head[3] == 'F') {
            return "pdf";
        }
        throw new ApiException(HttpStatus.BAD_REQUEST,
                "Invalid artwork file. Only PNG, JPG, or PDF files are allowed.");
    }

    private String storeArtwork(MultipartFile file, String ext) {
        String name = UUID.randomUUID() + "." + ext;
        try {
            Files.createDirectories(uploadDir);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, uploadDir.resolve(name));
            }
            return name;
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "The artwork file could not be saved. Please try again.");
        }
    }

    private void deleteQuietly(String name) {
        try {
            Files.deleteIfExists(uploadDir.resolve(name));
        } catch (IOException ignored) {
            // nothing more we can do
        }
    }

    // ---------- helpers ----------

    private String normalize(String referenceCode) {
        String code = referenceCode == null ? "" : referenceCode.trim().toUpperCase();
        if (!code.matches("^PO-\\d{4,}$")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid reference code format (example: PO-0012).");
        }
        return code;
    }

    private PrintOrder findByCode(String referenceCode) {
        return orderRepo.findByReferenceCode(normalize(referenceCode))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
                        "Print order not found. Please check the reference code."));
    }

    private PrintOrderTrackResponse toTrackResponse(PrintOrder o) {
        PrintMaterial m = o.getMaterial();
        return new PrintOrderTrackResponse(o.getReferenceCode(), m.getPrintType(), m.getMaterialName(),
                o.getWidthFt(), o.getHeightFt(), o.getQuantity(), o.getTotalPrice(),
                o.getStatus(), o.getOrderedAt());
    }

    private PrintOrderAdminResponse toAdminResponse(PrintOrder o) {
        PrintMaterial m = o.getMaterial();
        return new PrintOrderAdminResponse(o.getPrintOrderId(), o.getReferenceCode(), o.getClientName(),
                o.getContactNumber(), m.getMaterialId(), m.getMaterialName(), m.getPrintType(),
                o.getWidthFt(), o.getHeightFt(), o.getQuantity(), o.getUnitPrice(), o.getTotalPrice(),
                o.getSpecialInstructions(), "/api/admin/print-orders/" + o.getReferenceCode() + "/artwork",
                o.getStatus(), o.getProcessedBy() == null ? null : o.getProcessedBy().getFullName(),
                o.getOrderedAt());
    }
}
