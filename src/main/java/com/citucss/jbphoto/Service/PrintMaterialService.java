package com.citucss.jbphoto.Service;

import com.citucss.jbphoto.Dto.PrintMaterialRequest;
import com.citucss.jbphoto.Dto.PrintMaterialResponse;
import com.citucss.jbphoto.Dto.PrintQuoteRequest;
import com.citucss.jbphoto.Dto.PrintQuoteResponse;
import com.citucss.jbphoto.Entity.PrintMaterial;
import com.citucss.jbphoto.Enums.PrintType;
import com.citucss.jbphoto.Exceptions.ApiException;
import com.citucss.jbphoto.Repository.PrintMaterialRepository;
import com.citucss.jbphoto.Repository.PrintOrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

@Service
public class PrintMaterialService {

    // Sanity cap per order so totals always fit the DECIMAL(10,2) column
    public static final int MAX_QUANTITY = 1000;

    public record Pricing(BigDecimal area, BigDecimal rate, BigDecimal pricePerPiece,
                          BigDecimal totalPrice, boolean minimumChargeApplied) {}

    private final PrintMaterialRepository materialRepo;
    private final PrintOrderRepository orderRepo;

    public PrintMaterialService(PrintMaterialRepository materialRepo, PrintOrderRepository orderRepo) {
        this.materialRepo = materialRepo;
        this.orderRepo = orderRepo;
    }

    // ---------- Client side ----------

    @Transactional(readOnly = true)
    public List<PrintMaterialResponse> getActiveMaterials() {
        return materialRepo.findByIsActiveTrueOrderByPrintTypeAscMaterialNameAsc()
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public PrintMaterialResponse getActiveMaterialById(Integer id) {
        PrintMaterial m = find(id);
        if (!m.isActive()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Print material is not available.");
        }
        return toResponse(m);
    }

    // Instant price quote (O3 M2 T1)
    @Transactional(readOnly = true)
    public PrintQuoteResponse calculateQuote(PrintQuoteRequest req) {
        PrintMaterial m = find(req.materialId());
        Pricing p = price(m, req.widthFt(), req.heightFt(), req.quantity());
        return new PrintQuoteResponse(m.getMaterialId(), m.getMaterialName(), m.getPrintType(),
                p.area(), p.rate(), p.pricePerPiece(), req.quantity(), p.totalPrice(),
                p.minimumChargeApplied());
    }

    // ---------- Admin side (O3 M2 T3) ----------

    @Transactional(readOnly = true)
    public List<PrintMaterialResponse> getAllForAdmin() {
        return materialRepo.findAllByOrderByPrintTypeAscMaterialNameAsc()
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public PrintMaterialResponse create(PrintMaterialRequest req) {
        validate(req);
        PrintMaterial m = new PrintMaterial();
        apply(m, req);
        m.setActive(true);
        return toResponse(materialRepo.save(m));
    }

    @Transactional
    public PrintMaterialResponse update(Integer id, PrintMaterialRequest req) {
        PrintMaterial m = find(id);
        validate(req);
        if (m.getPrintType() != req.printType() && orderRepo.existsByMaterialMaterialId(id)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "The print type cannot be changed because this material already has orders.");
        }
        apply(m, req);
        return toResponse(materialRepo.save(m));
    }

    // Delete if never ordered; deactivate if used by any order (regardless of status)
    @Transactional
    public Map<String, String> deleteOrDeactivate(Integer id) {
        PrintMaterial m = find(id);
        if (orderRepo.existsByMaterialMaterialId(id)) {
            m.setActive(false);
            materialRepo.save(m);
            return Map.of("action", "DEACTIVATED",
                    "message", "Material has existing orders and was deactivated.");
        }
        materialRepo.delete(m);
        return Map.of("action", "DELETED", "message", "Material permanently deleted.");
    }

    // ---------- Pricing (shared with PrintOrderService) ----------

    /**
     * Validates the request against the material and computes the price.
     * Tarpaulin: price per piece = max(width x height x rate, minCharge); total = per piece x quantity.
     * Mug: price per piece = rate; quantity must not exceed stock.
     */
    public Pricing price(PrintMaterial m, BigDecimal width, BigDecimal height, Integer quantity) {
        if (!m.isActive()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "This material is no longer available.");
        }
        if (quantity == null || quantity <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Quantity must be greater than zero.");
        }
        if (quantity > MAX_QUANTITY) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Quantity cannot exceed " + MAX_QUANTITY + " per order.");
        }

        if (m.getPrintType() == PrintType.MUG) {
            int stock = m.getStockQuantity() == null ? 0 : m.getStockQuantity();
            if (quantity > stock) {
                throw new ApiException(HttpStatus.CONFLICT,
                        stock == 0 ? "This mug is out of stock."
                                : "Only " + stock + " in stock. Please lower the quantity.");
            }
            BigDecimal total = m.getUnitPrice().multiply(BigDecimal.valueOf(quantity))
                    .setScale(2, RoundingMode.HALF_UP);
            return new Pricing(null, m.getUnitPrice(), m.getUnitPrice(), total, false);
        }

        requireWithin("Width", width, m.getMinWidthFt(), m.getMaxWidthFt());
        requireWithin("Height", height, m.getMinHeightFt(), m.getMaxHeightFt());

        BigDecimal area = width.multiply(height).setScale(2, RoundingMode.HALF_UP);
        BigDecimal perPiece = area.multiply(m.getUnitPrice()).setScale(2, RoundingMode.HALF_UP);
        boolean minApplied = false;
        if (m.getMinCharge() != null && perPiece.compareTo(m.getMinCharge()) < 0) {
            perPiece = m.getMinCharge().setScale(2, RoundingMode.HALF_UP);
            minApplied = true;
        }
        BigDecimal total = perPiece.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
        return new Pricing(area, m.getUnitPrice(), perPiece, total, minApplied);
    }

    // ---------- helpers ----------

    private void requireWithin(String label, BigDecimal value, BigDecimal min, BigDecimal max) {
        if (value == null || value.signum() <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    label + " is required and must be greater than zero.");
        }
        if ((min != null && value.compareTo(min) < 0) || (max != null && value.compareTo(max) > 0)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, label + " must be between "
                    + plain(min) + " and " + plain(max) + " ft.");
        }
    }

    private static String plain(BigDecimal v) {
        return v == null ? "?" : v.stripTrailingZeros().toPlainString();
    }

    private void validate(PrintMaterialRequest r) {
        if (r.printType() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Print type is required.");
        }
        if (r.materialName() == null || r.materialName().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Material name is required.");
        }
        if (r.unitPrice() == null || r.unitPrice().signum() <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unit price must be greater than zero.");
        }
        if (r.minCharge() != null && r.minCharge().signum() <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Minimum charge must be greater than zero.");
        }
        if (r.printType() == PrintType.TARPAULIN) {
            requireRange("width", r.minWidthFt(), r.maxWidthFt());
            requireRange("height", r.minHeightFt(), r.maxHeightFt());
        } else {
            if (r.stockQuantity() == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Stock quantity is required for mugs.");
            }
            if (r.stockQuantity() < 0) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Stock quantity cannot be negative.");
            }
        }
    }

    private void requireRange(String label, BigDecimal min, BigDecimal max) {
        if (min == null || max == null || min.signum() <= 0 || max.signum() <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Minimum and maximum " + label + " are required and must be greater than zero.");
        }
        if (min.compareTo(max) >= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Minimum " + label + " must be less than the maximum " + label + ".");
        }
    }

    private void apply(PrintMaterial m, PrintMaterialRequest r) {
        m.setPrintType(r.printType());
        m.setMaterialName(r.materialName().trim());
        m.setSpecification(r.specification());
        m.setUnitPrice(r.unitPrice().setScale(2, RoundingMode.HALF_UP));

        String unit = r.unitOfMeasure() == null ? "" : r.unitOfMeasure().trim();
        if (r.printType() == PrintType.TARPAULIN) {
            m.setUnitOfMeasure(unit.isEmpty() ? "sq ft" : unit);
            m.setMinCharge(r.minCharge() == null ? null : r.minCharge().setScale(2, RoundingMode.HALF_UP));
            m.setMinWidthFt(r.minWidthFt().setScale(2, RoundingMode.HALF_UP));
            m.setMaxWidthFt(r.maxWidthFt().setScale(2, RoundingMode.HALF_UP));
            m.setMinHeightFt(r.minHeightFt().setScale(2, RoundingMode.HALF_UP));
            m.setMaxHeightFt(r.maxHeightFt().setScale(2, RoundingMode.HALF_UP));
            m.setStockQuantity(null);
        } else {
            m.setUnitOfMeasure(unit.isEmpty() ? "piece" : unit);
            m.setMinCharge(null);
            m.setMinWidthFt(null);
            m.setMaxWidthFt(null);
            m.setMinHeightFt(null);
            m.setMaxHeightFt(null);
            m.setStockQuantity(r.stockQuantity());
        }
    }

    private PrintMaterial find(Integer id) {
        return materialRepo.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Print material not found."));
    }

    public PrintMaterialResponse toResponse(PrintMaterial m) {
        return new PrintMaterialResponse(m.getMaterialId(), m.getPrintType(), m.getMaterialName(),
                m.getSpecification(), m.getUnitOfMeasure(), m.getUnitPrice(), m.getMinCharge(),
                m.getMinWidthFt(), m.getMaxWidthFt(), m.getMinHeightFt(), m.getMaxHeightFt(),
                m.getStockQuantity(), m.isActive());
    }
}
