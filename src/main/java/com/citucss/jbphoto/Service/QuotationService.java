package com.citucss.jbphoto.Service;

import com.citucss.jbphoto.Dto.EstimateRequest;
import com.citucss.jbphoto.Dto.EstimateResponse;
import com.citucss.jbphoto.Dto.QuotationAddOnResponse;
import com.citucss.jbphoto.Dto.QuotationResponse;
import com.citucss.jbphoto.Dto.QuotationReviewRequest;
import com.citucss.jbphoto.Dto.QuotationSubmitRequest;
import com.citucss.jbphoto.Dto.QuotationTrackResponse;
import com.citucss.jbphoto.Entity.Admin;
import com.citucss.jbphoto.Entity.PackageAddOn;
import com.citucss.jbphoto.Entity.PhotographyPackage;
import com.citucss.jbphoto.Entity.QuotationAddOn;
import com.citucss.jbphoto.Entity.QuotationAddOnId;
import com.citucss.jbphoto.Entity.QuotationRequest;
import com.citucss.jbphoto.Entity.ServiceRecord;
import com.citucss.jbphoto.Enums.QuotationStatus;
import com.citucss.jbphoto.Enums.ServiceType;
import com.citucss.jbphoto.Exceptions.ApiException;
import com.citucss.jbphoto.Repository.AdminRepository;
import com.citucss.jbphoto.Repository.PackageAddOnRepository;
import com.citucss.jbphoto.Repository.PhotographyPackageRepository;
import com.citucss.jbphoto.Repository.QuotationAddOnRepository;
import com.citucss.jbphoto.Repository.QuotationRequestRepository;
import com.citucss.jbphoto.Repository.ServiceRecordRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class QuotationService {

    private static final int REMARKS_MAX_LENGTH = 255; // services.remarks is varchar(255)

    private final QuotationRequestRepository quotationRepository;
    private final QuotationAddOnRepository quotationAddOnRepository;
    private final PhotographyPackageRepository packageRepository;
    private final PackageAddOnRepository addOnRepository;
    private final AdminRepository adminRepository;
    private final ServiceRecordRepository serviceRepository;

    public QuotationService(
            QuotationRequestRepository quotationRepository,
            QuotationAddOnRepository quotationAddOnRepository,
            PhotographyPackageRepository packageRepository,
            PackageAddOnRepository addOnRepository,
            AdminRepository adminRepository,
            ServiceRecordRepository serviceRepository) {
        this.quotationRepository = quotationRepository;
        this.quotationAddOnRepository = quotationAddOnRepository;
        this.packageRepository = packageRepository;
        this.addOnRepository = addOnRepository;
        this.adminRepository = adminRepository;
        this.serviceRepository = serviceRepository;
    }

    // Client: live cost estimator
    @Transactional(readOnly = true)
    public EstimateResponse calculateEstimate(EstimateRequest request) {
        CalculationResult calc = computePricing(
                request.packageId(),
                request.headcount(),
                request.addOnIds());

        return new EstimateResponse(
                calc.baseTotal,
                calc.addOnsTotal,
                calc.subtotal,
                calc.discountAmount,
                calc.estimatedTotal,
                calc.bulkDiscountApplied
        );
    }

    // Client: submit a quotation request.
    // Creates the shared services row first, then the quotation, and issues the Q- reference code.
    @Transactional
    public QuotationTrackResponse submitQuotation(QuotationSubmitRequest request) {
        if (request.clientName() == null || request.clientName().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Client name is required.");
        }
        if (request.contactNumber() == null || request.contactNumber().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Contact number is required.");
        }

        // The price is always recalculated on the server. Nothing from the client is trusted.
        CalculationResult calc = computePricing(
                request.packageId(),
                request.headcount(),
                request.addOnIds());

        // 1. Shared record (client name, contact number, created_at). Remarks and handled_by stay empty.
        ServiceRecord service = new ServiceRecord();
        service.setServiceType(ServiceType.QUOTATION);
        service.setClientName(request.clientName().trim());
        service.setContactNumber(request.contactNumber().trim());
        service = serviceRepository.save(service);

        // 2. The quotation itself
        QuotationRequest quotation = new QuotationRequest();
        quotation.setService(service);
        // Temporary unique value so the first save succeeds. The real Q- code needs the ID.
        quotation.setReferenceCode(ReferenceCodeUtil.temp());
        quotation.setOrganization(request.organization());
        quotation.setEmail(request.email());
        quotation.setClientNotes(request.clientNotes());
        quotation.setPhotographyPackage(calc.photographyPackage);
        quotation.setHeadcount(request.headcount());
        quotation.setSubtotal(calc.subtotal);
        quotation.setDiscountAmount(calc.discountAmount);
        quotation.setEstimatedTotal(calc.estimatedTotal);
        quotation.setFinalPrice(null);
        quotation.setStatus(QuotationStatus.PENDING);

        // First save: the database creates the ID
        QuotationRequest saved = quotationRepository.save(quotation);

        // Second save: replace the temporary value with the real code, for example Q-0007
        saved.setReferenceCode(ReferenceCodeUtil.format("Q", saved.getQuotationId()));
        saved = quotationRepository.save(saved);

        List<QuotationAddOn> savedAddOns = new ArrayList<>();
        for (PackageAddOn addOn : calc.selectedAddOns) {
            QuotationAddOnId id = new QuotationAddOnId(saved.getQuotationId(), addOn.getAddOnId());
            QuotationAddOn qAddOn = new QuotationAddOn();
            qAddOn.setId(id);
            qAddOn.setQuotationRequest(saved);
            qAddOn.setPackageAddOn(addOn);
            qAddOn.setPriceAtQuotation(addOn.getPrice());
            savedAddOns.add(quotationAddOnRepository.save(qAddOn));
        }

        return toTrackResponse(saved, savedAddOns);
    }

    private BigDecimal requireValidFinalPrice(BigDecimal price, String message) {
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, message);
        }
        return price.setScale(2, RoundingMode.HALF_UP);
    }

    // Client: track a quotation by its Q- code.
    // Once the status is Quoted the response carries the final price and canBook = true.
    @Transactional(readOnly = true)
    public QuotationTrackResponse trackQuotation(String referenceCode) {
        QuotationRequest quotation = findByCodeOrThrow(referenceCode);
        List<QuotationAddOn> addOns = quotationAddOnRepository
                .findByQuotationRequestQuotationId(quotation.getQuotationId());
        return toTrackResponse(quotation, addOns);
    }

    // Admin: list quotation requests (optionally filtered by status), newest first
    @Transactional(readOnly = true)
    public List<QuotationResponse> getAllQuotations(QuotationStatus status) {
        List<QuotationRequest> list = (status != null)
                ? quotationRepository.findByStatusOrderByServiceCreatedAtDesc(status)
                : quotationRepository.findAllByOrderByServiceCreatedAtDesc();

        return list.stream()
                .map(q -> toAdminResponse(
                        q,
                        quotationAddOnRepository.findByQuotationRequestQuotationId(q.getQuotationId())))
                .toList();
    }

    // Admin: view a single quotation request
    @Transactional(readOnly = true)
    public QuotationResponse getQuotationById(Integer quotationId) {
        QuotationRequest quotation = quotationRepository.findById(quotationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Quotation request not found."));
        return toAdminResponse(quotation, quotationAddOnRepository
                .findByQuotationRequestQuotationId(quotation.getQuotationId()));
    }

    // Admin: look up a quotation by the Q- code (for example, the one typed into a booking form).
    // This never reads Objective 1 tables. The admin does the cross-check by hand.
    @Transactional(readOnly = true)
    public QuotationResponse getQuotationByReferenceCode(String referenceCode) {
        QuotationRequest quotation = findByCodeOrThrow(referenceCode);
        return toAdminResponse(quotation, quotationAddOnRepository
                .findByQuotationRequestQuotationId(quotation.getQuotationId()));
    }

    // Admin: update the status in strict order (PENDING -> QUOTED -> CLOSED).
    // CLOSED means the admin has concluded the quotation (the client booked, declined, or let it
    // expire). It does NOT mean the client accepted. The admin sets it manually.
    @Transactional
    public QuotationResponse reviewQuotation(
            Integer quotationId,
            QuotationReviewRequest request,
            Integer adminId) {

        QuotationRequest quotation = quotationRepository.findById(quotationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Quotation request not found."));

        if (request.status() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Target quotation status is required.");
        }
        if (request.remarks() != null && request.remarks().length() > REMARKS_MAX_LENGTH) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Remarks must be " + REMARKS_MAX_LENGTH + " characters or less.");
        }

        Admin admin = adminRepository.findById(adminId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Admin session is invalid."));

        QuotationStatus currentStatus = quotation.getStatus();
        QuotationStatus nextStatus = request.status();

        if (currentStatus == QuotationStatus.PENDING && nextStatus == QuotationStatus.QUOTED) {
            quotation.setFinalPrice(requireValidFinalPrice(request.finalPrice(),
                    "A final price greater than zero is required before marking a request as Quoted."));
            quotation.setStatus(QuotationStatus.QUOTED);
        } else if (currentStatus == QuotationStatus.QUOTED && nextStatus == QuotationStatus.QUOTED) {
            // Correction path: fix a mistaken final price while the request is still Quoted
            quotation.setFinalPrice(requireValidFinalPrice(request.finalPrice(),
                    "A new final price greater than zero is required to correct the price."));
        } else if (currentStatus == QuotationStatus.QUOTED && nextStatus == QuotationStatus.CLOSED) {
            if (request.finalPrice() != null) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "The final price cannot be changed when closing a request.");
            }
            quotation.setStatus(QuotationStatus.CLOSED);
        } else {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid status transition from " + currentStatus + " to " + nextStatus
                            + ". Allowed: PENDING -> QUOTED, QUOTED -> QUOTED (price correction only), QUOTED -> CLOSED.");
        }

        // The admin who acted and the admin-only remarks are stored on the shared services row
        ServiceRecord service = quotation.getService();
        service.setHandledBy(admin);
        if (request.remarks() != null) {
            String cleaned = request.remarks().trim();
            service.setRemarks(cleaned.isEmpty() ? null : cleaned);
        }
        serviceRepository.save(service);

        QuotationRequest updated = quotationRepository.save(quotation);
        return toAdminResponse(updated, quotationAddOnRepository
                .findByQuotationRequestQuotationId(updated.getQuotationId()));
    }

    private QuotationRequest findByCodeOrThrow(String referenceCode) {
        if (referenceCode == null || referenceCode.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Reference code is required.");
        }
        return quotationRepository.findByReferenceCodeIgnoreCase(referenceCode.trim())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Quotation request not found."));
    }

    private CalculationResult computePricing(Integer packageId, Integer headcount, List<Integer> addOnIds) {
        if (packageId == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Package ID is required.");
        }
        if (headcount == null || headcount <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Student headcount must be greater than zero.");
        }

        PhotographyPackage pkg = packageRepository.findById(packageId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Photography package not found."));

        if (!pkg.isActive()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Selected photography package is inactive.");
        }

        // Deduplicate addOnIds so composite PK (quotation_id, add_on_id) is never violated
        List<PackageAddOn> selectedAddOns = new ArrayList<>();
        BigDecimal addOnsTotal = BigDecimal.ZERO;

        if (addOnIds != null && !addOnIds.isEmpty()) {
            Set<Integer> uniqueIds = new LinkedHashSet<>(addOnIds);
            if (uniqueIds.contains(null)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Add-on IDs cannot be null.");
            }
            for (Integer addOnId : uniqueIds) {
                PackageAddOn addOn = addOnRepository.findById(addOnId)
                        .orElseThrow(() -> new ApiException(
                                HttpStatus.NOT_FOUND, "Add-on not found: ID " + addOnId));

                if (!addOn.isActive()) {
                    throw new ApiException(
                            HttpStatus.BAD_REQUEST,
                            "Add-on '" + addOn.getAddOnName() + "' is no longer available.");
                }
                if (!addOn.getPhotographyPackage().getPackageId().equals(pkg.getPackageId())) {
                    throw new ApiException(
                            HttpStatus.BAD_REQUEST,
                            "Add-on '" + addOn.getAddOnName() + "' does not belong to the selected package.");
                }

                selectedAddOns.add(addOn);
                addOnsTotal = addOnsTotal.add(addOn.getPrice().multiply(BigDecimal.valueOf(headcount)));
            }
        }

        BigDecimal baseTotal = pkg.getBasePricePerStudent()
                .multiply(BigDecimal.valueOf(headcount))
                .setScale(2, RoundingMode.HALF_UP);

        addOnsTotal = addOnsTotal.setScale(2, RoundingMode.HALF_UP);
        BigDecimal subtotal = baseTotal.add(addOnsTotal).setScale(2, RoundingMode.HALF_UP);

        boolean qualifiesForDiscount = pkg.getBulkMinHeadcount() != null
                && headcount >= pkg.getBulkMinHeadcount()
                && pkg.getBulkDiscountPercent() != null
                && pkg.getBulkDiscountPercent().compareTo(BigDecimal.ZERO) > 0;

        BigDecimal discountAmount = qualifiesForDiscount
                ? subtotal.multiply(pkg.getBulkDiscountPercent())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        BigDecimal estimatedTotal = subtotal.subtract(discountAmount).setScale(2, RoundingMode.HALF_UP);

        return new CalculationResult(
                pkg,
                selectedAddOns,
                baseTotal,
                addOnsTotal,
                subtotal,
                discountAmount,
                estimatedTotal,
                qualifiesForDiscount
        );
    }

    private List<QuotationAddOnResponse> toAddOnResponses(List<QuotationAddOn> addOns) {
        return addOns.stream()
                .map(qa -> new QuotationAddOnResponse(
                        qa.getPackageAddOn().getAddOnId(),
                        qa.getPackageAddOn().getAddOnName(),
                        qa.getPriceAtQuotation()
                ))
                .toList();
    }

    // Client view: no contact details, no admin remarks
    private QuotationTrackResponse toTrackResponse(QuotationRequest q, List<QuotationAddOn> addOns) {
        return new QuotationTrackResponse(
                q.getReferenceCode(),
                q.getService().getClientName(),
                q.getOrganization(),
                q.getPhotographyPackage().getPackageName(),
                q.getPhotographyPackage().getPackageTier(),
                q.getHeadcount(),
                q.getSubtotal(),
                q.getDiscountAmount(),
                q.getEstimatedTotal(),
                q.getFinalPrice(),
                q.getClientNotes(),
                q.getStatus(),
                q.getStatus() == QuotationStatus.QUOTED,
                q.getService().getCreatedAt(),
                toAddOnResponses(addOns)
        );
    }

    // Admin view: everything, including contact details and the admin-only remarks
    private QuotationResponse toAdminResponse(QuotationRequest q, List<QuotationAddOn> addOns) {
        ServiceRecord service = q.getService();
        return new QuotationResponse(
                q.getQuotationId(),
                q.getReferenceCode(),
                service.getClientName(),
                q.getOrganization(),
                service.getContactNumber(),
                q.getEmail(),
                q.getPhotographyPackage().getPackageName(),
                q.getPhotographyPackage().getPackageTier(),
                q.getPhotographyPackage().getPackageId(),
                q.getHeadcount(),
                q.getSubtotal(),
                q.getDiscountAmount(),
                q.getEstimatedTotal(),
                q.getFinalPrice(),
                q.getClientNotes(),
                service.getRemarks(),
                q.getStatus(),
                service.getHandledBy() != null ? service.getHandledBy().getFullName() : null,
                service.getCreatedAt(),
                toAddOnResponses(addOns)
        );
    }

    private record CalculationResult(
            PhotographyPackage photographyPackage,
            List<PackageAddOn> selectedAddOns,
            BigDecimal baseTotal,
            BigDecimal addOnsTotal,
            BigDecimal subtotal,
            BigDecimal discountAmount,
            BigDecimal estimatedTotal,
            boolean bulkDiscountApplied
    ) {}
}