package com.citucss.jbphoto.Service;

import com.citucss.jbphoto.Dto.EstimateRequest;
import com.citucss.jbphoto.Dto.EstimateResponse;
import com.citucss.jbphoto.Dto.QuotationAddOnResponse;
import com.citucss.jbphoto.Dto.QuotationResponse;
import com.citucss.jbphoto.Dto.QuotationReviewRequest;
import com.citucss.jbphoto.Dto.QuotationSubmitRequest;
import com.citucss.jbphoto.Entity.Admin;
import com.citucss.jbphoto.Entity.PackageAddOn;
import com.citucss.jbphoto.Entity.PhotographyPackage;
import com.citucss.jbphoto.Entity.QuotationAddOn;
import com.citucss.jbphoto.Entity.QuotationAddOnId;
import com.citucss.jbphoto.Entity.QuotationRequest;
import com.citucss.jbphoto.Enums.QuotationStatus;
import com.citucss.jbphoto.Exceptions.ApiException;
import com.citucss.jbphoto.Repository.AdminRepository;
import com.citucss.jbphoto.Repository.PackageAddOnRepository;
import com.citucss.jbphoto.Repository.PhotographyPackageRepository;
import com.citucss.jbphoto.Repository.QuotationAddOnRepository;
import com.citucss.jbphoto.Repository.QuotationRequestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class QuotationService {

    private final QuotationRequestRepository quotationRepository;
    private final QuotationAddOnRepository quotationAddOnRepository;
    private final PhotographyPackageRepository packageRepository;
    private final PackageAddOnRepository addOnRepository;
    private final AdminRepository adminRepository;

    public QuotationService(
            QuotationRequestRepository quotationRepository,
            QuotationAddOnRepository quotationAddOnRepository,
            PhotographyPackageRepository packageRepository,
            PackageAddOnRepository addOnRepository,
            AdminRepository adminRepository) {
        this.quotationRepository = quotationRepository;
        this.quotationAddOnRepository = quotationAddOnRepository;
        this.packageRepository = packageRepository;
        this.addOnRepository = addOnRepository;
        this.adminRepository = adminRepository;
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

    // Client: submit quotation request (recalculates price server-side and issues QT- reference code)
    @Transactional
    public QuotationResponse submitQuotation(QuotationSubmitRequest request) {
        // Required contact details (checked before anything is saved)
        if (request.clientName() == null || request.clientName().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Client name is required.");
        }
        if (request.contactNumber() == null || request.contactNumber().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Contact number is required.");
        }

        CalculationResult calc = computePricing(
                request.packageId(),
                request.headcount(),
                request.addOnIds());

        QuotationRequest quotation = new QuotationRequest();
        // Temporary unique value so the first save succeeds. The real QT- code needs the ID.
        quotation.setReferenceCode(ReferenceCodeUtil.temp());
        quotation.setClientName(request.clientName().trim());
        quotation.setOrganization(request.organization());
        quotation.setContactNumber(request.contactNumber().trim());
        quotation.setEmail(request.email());
        quotation.setPhotographyPackage(calc.photographyPackage);
        quotation.setHeadcount(request.headcount());
        quotation.setSubtotal(calc.subtotal);
        quotation.setDiscountAmount(calc.discountAmount);
        quotation.setEstimatedTotal(calc.estimatedTotal);
        quotation.setFinalPrice(null);
        quotation.setRemarks(request.remarks());
        quotation.setStatus(QuotationStatus.PENDING);
        quotation.setReviewedBy(null);
        quotation.setSubmittedAt(LocalDateTime.now());

        // First save: the database creates the ID
        QuotationRequest savedQuotation = quotationRepository.save(quotation);

        // Second save: replace the temporary value with the real code, for example QT-0007
        savedQuotation.setReferenceCode(
                ReferenceCodeUtil.format("QT", savedQuotation.getQuotationId()));
        savedQuotation = quotationRepository.save(savedQuotation);

        List<QuotationAddOn> savedAddOns = new ArrayList<>();
        for (PackageAddOn addOn : calc.selectedAddOns) {
            QuotationAddOnId id = new QuotationAddOnId(savedQuotation.getQuotationId(), addOn.getAddOnId());
            QuotationAddOn qAddOn = new QuotationAddOn();
            qAddOn.setId(id);
            qAddOn.setQuotationRequest(savedQuotation);
            qAddOn.setPackageAddOn(addOn);
            qAddOn.setPriceAtQuotation(addOn.getPrice());
            savedAddOns.add(quotationAddOnRepository.save(qAddOn));
        }

        return toQuotationResponse(savedQuotation, savedAddOns);
    }

    // Client: track quotation by reference code
    @Transactional(readOnly = true)
    public QuotationResponse trackQuotation(String referenceCode) {
        QuotationRequest quotation = quotationRepository.findByReferenceCode(referenceCode.trim())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Quotation request not found."));

        List<QuotationAddOn> addOns = quotationAddOnRepository
                .findByQuotationRequestQuotationId(quotation.getQuotationId());

        return toQuotationResponse(quotation, addOns);
    }

    // Admin: list quotation requests (optionally filtered by status)
    @Transactional(readOnly = true)
    public List<QuotationResponse> getAllQuotations(QuotationStatus status) {
        List<QuotationRequest> list = (status != null)
                ? quotationRepository.findByStatusOrderBySubmittedAtDesc(status)
                : quotationRepository.findAllByOrderBySubmittedAtDesc();

        return list.stream()
                .map(q -> toQuotationResponse(
                        q,
                        quotationAddOnRepository.findByQuotationRequestQuotationId(q.getQuotationId())))
                .toList();
    }

    // Admin: view single quotation request
    @Transactional(readOnly = true)
    public QuotationResponse getQuotationById(Integer quotationId) {
        QuotationRequest quotation = quotationRepository.findById(quotationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Quotation request not found."));

        List<QuotationAddOn> addOns = quotationAddOnRepository
                .findByQuotationRequestQuotationId(quotation.getQuotationId());

        return toQuotationResponse(quotation, addOns);
    }

    // Admin: update quotation status in strict order (PENDING -> QUOTED -> CLOSED)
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

        Admin admin = adminRepository.findById(adminId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Admin session is invalid."));

        QuotationStatus currentStatus = quotation.getStatus();
        QuotationStatus nextStatus = request.status();

        if (currentStatus == QuotationStatus.PENDING && nextStatus == QuotationStatus.QUOTED) {
            if (request.finalPrice() == null || request.finalPrice().compareTo(BigDecimal.ZERO) <= 0) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "A final price greater than zero is required before marking a request as Quoted.");
            }
            quotation.setFinalPrice(request.finalPrice().setScale(2, RoundingMode.HALF_UP));
            quotation.setStatus(QuotationStatus.QUOTED);
        } else if (currentStatus == QuotationStatus.QUOTED && nextStatus == QuotationStatus.CLOSED) {
            if (request.finalPrice() != null) {
                if (request.finalPrice().compareTo(BigDecimal.ZERO) <= 0) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Final price must be greater than zero.");
                }
                quotation.setFinalPrice(request.finalPrice().setScale(2, RoundingMode.HALF_UP));
            }
            quotation.setStatus(QuotationStatus.CLOSED);
        } else {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid status transition from " + currentStatus + " to " + nextStatus
                            + ". Status must follow PENDING -> QUOTED -> CLOSED.");
        }

        if (request.remarks() != null) {
            quotation.setRemarks(request.remarks());
        }
        quotation.setReviewedBy(admin);

        QuotationRequest updated = quotationRepository.save(quotation);
        List<QuotationAddOn> addOns = quotationAddOnRepository
                .findByQuotationRequestQuotationId(updated.getQuotationId());

        return toQuotationResponse(updated, addOns);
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
                addOnsTotal = addOnsTotal.add(addOn.getPrice());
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

    private QuotationResponse toQuotationResponse(QuotationRequest q, List<QuotationAddOn> addOns) {
        List<QuotationAddOnResponse> addOnResponses = addOns.stream()
                .map(qa -> new QuotationAddOnResponse(
                        qa.getPackageAddOn().getAddOnId(),
                        qa.getPackageAddOn().getAddOnName(),
                        qa.getPriceAtQuotation()
                ))
                .toList();

        // The argument order must match the field order of the QuotationResponse record.
        // The package name now comes before the package ID. If the compiler still complains,
        // open QuotationResponse.java and match its field order exactly.
        return new QuotationResponse(
                q.getQuotationId(),
                q.getReferenceCode(),
                q.getClientName(),
                q.getOrganization(),
                q.getContactNumber(),
                q.getEmail(),
                q.getPhotographyPackage().getPackageName(),
                q.getPhotographyPackage().getPackageId(),
                q.getHeadcount(),
                q.getSubtotal(),
                q.getDiscountAmount(),
                q.getEstimatedTotal(),
                q.getFinalPrice(),
                q.getRemarks(),
                q.getStatus(),
                q.getReviewedBy() != null ? q.getReviewedBy().getFullName() : null,
                q.getSubmittedAt(),
                addOnResponses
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