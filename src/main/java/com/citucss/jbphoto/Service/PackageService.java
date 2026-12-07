package com.citucss.jbphoto.Service;

import com.citucss.jbphoto.Dto.AddOnRequest;
import com.citucss.jbphoto.Dto.AddOnResponse;
import com.citucss.jbphoto.Dto.PackageRequest;
import com.citucss.jbphoto.Dto.PackageResponse;
import com.citucss.jbphoto.Entity.PackageAddOn;
import com.citucss.jbphoto.Entity.PhotographyPackage;
import com.citucss.jbphoto.Enums.QuotationStatus;
import com.citucss.jbphoto.Exceptions.ApiException;
import com.citucss.jbphoto.Repository.PackageAddOnRepository;
import com.citucss.jbphoto.Repository.PhotographyPackageRepository;
import com.citucss.jbphoto.Repository.QuotationAddOnRepository;
import com.citucss.jbphoto.Repository.QuotationRequestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Sort;
@Service
public class PackageService {

    private final PhotographyPackageRepository packageRepository;
    private final PackageAddOnRepository addOnRepository;
    private final QuotationRequestRepository quotationRepository;
    private final QuotationAddOnRepository quotationAddOnRepository;

    public PackageService(
            PhotographyPackageRepository packageRepository,
            PackageAddOnRepository addOnRepository,
            QuotationRequestRepository quotationRepository,
            QuotationAddOnRepository quotationAddOnRepository) {
        this.packageRepository = packageRepository;
        this.addOnRepository = addOnRepository;
        this.quotationRepository = quotationRepository;
        this.quotationAddOnRepository = quotationAddOnRepository;
    }

    // Client: browse active packages with their active add-ons
    @Transactional(readOnly = true)
    public List<PackageResponse> getActivePackages() {
        return packageRepository.findByIsActiveTrueOrderByPackageIdAsc()
                .stream()
                .map(pkg -> toPackageResponse(pkg, true))
                .toList();
    }

    // Client: view single active package details
    @Transactional(readOnly = true)
    public PackageResponse getActivePackageById(Integer packageId) {
        PhotographyPackage pkg = findPackageOrThrow(packageId);
        if (!pkg.isActive()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Photography package is not available.");
        }
        return toPackageResponse(pkg, true);
    }

    // Admin: view all packages (including inactive) and all add-ons
    @Transactional(readOnly = true)
    public List<PackageResponse> getAllPackagesForAdmin() {
        return packageRepository.findAll(Sort.by("packageId"))
                .stream()
                .map(pkg -> toPackageResponse(pkg, false))
                .toList();
    }

    // Admin: create photography package
    @Transactional
    public PackageResponse createPackage(PackageRequest request) {
        validatePackageRequest(request, null);

        PhotographyPackage pkg = new PhotographyPackage();
        applyPackageFields(pkg, request);
        pkg.setActive(true);

        PhotographyPackage saved = packageRepository.save(pkg);
        return toPackageResponse(saved, false);
    }

    // Admin: update photography package
    @Transactional
    public PackageResponse updatePackage(Integer packageId, PackageRequest request) {
        PhotographyPackage pkg = findPackageOrThrow(packageId);
        validatePackageRequest(request, packageId);

        applyPackageFields(pkg, request);
        PhotographyPackage saved = packageRepository.save(pkg);
        return toPackageResponse(saved, false);
    }

    // Admin: delete package if unused, deactivate if used in non-pending quotations, block if pending
    @Transactional
    public Map<String, String> deleteOrDeactivatePackage(Integer packageId) {
        PhotographyPackage pkg = findPackageOrThrow(packageId);

        if (quotationRepository.existsByPhotographyPackagePackageIdAndStatus(packageId, QuotationStatus.PENDING)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot delete or deactivate package with pending quotation requests.");
        }

        if (quotationRepository.existsByPhotographyPackagePackageId(packageId)) {
            pkg.setActive(false);
            packageRepository.save(pkg);
            return Map.of("action", "DEACTIVATED", "message", "Package has existing quotations and was deactivated.");
        }

        addOnRepository.deleteAll(addOnRepository.findByPhotographyPackagePackageId(packageId));
        packageRepository.delete(pkg);
        return Map.of("action", "DELETED", "message", "Package permanently deleted.");
    }

    // Admin: turn a deactivated package back on
    @Transactional
    public PackageResponse reactivatePackage(Integer packageId) {
        PhotographyPackage pkg = findPackageOrThrow(packageId);
        if (pkg.isActive()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Package is already active.");
        }
        pkg.setActive(true);
        return toPackageResponse(packageRepository.save(pkg), false);
    }

    // Admin: turn a deactivated add-on back on (its package must be active)
    @Transactional
    public AddOnResponse reactivateAddOn(Integer addOnId) {
        PackageAddOn addOn = findAddOnOrThrow(addOnId);
        if (addOn.isActive()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Add-on is already active.");
        }
        if (!addOn.getPhotographyPackage().isActive()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Reactivate the package first.");
        }
        addOn.setActive(true);
        return toAddOnResponse(addOnRepository.save(addOn));
    }

    @Transactional
    public PackageResponse deactivatePackage(Integer packageId) {
        PhotographyPackage pkg = findPackageOrThrow(packageId);
        if (!pkg.isActive()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Package is already deactivated.");
        }
        if (quotationRepository.existsByPhotographyPackagePackageIdAndStatus(
                packageId, QuotationStatus.PENDING)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Cannot deactivate a package with pending quotation requests.");
        }
        pkg.setActive(false);
        return toPackageResponse(packageRepository.save(pkg), false);
    }


    @Transactional
    public AddOnResponse deactivateAddOn(Integer addOnId) {
        PackageAddOn addOn = findAddOnOrThrow(addOnId);
        if (!addOn.isActive()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Add-on is already deactivated.");
        }
        if (quotationAddOnRepository.existsByPackageAddOnAddOnIdAndQuotationRequestStatus(
                addOnId, QuotationStatus.PENDING)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Cannot deactivate an add-on used by pending quotation requests.");
        }
        addOn.setActive(false);
        return toAddOnResponse(addOnRepository.save(addOn));
    }


    // Admin: add an add-on to a package
    @Transactional
    public AddOnResponse createAddOn(Integer packageId, AddOnRequest request) {
        PhotographyPackage pkg = findPackageOrThrow(packageId);
        validateAddOnRequest(request);

        PackageAddOn addOn = new PackageAddOn();
        addOn.setPhotographyPackage(pkg);
        addOn.setAddOnName(request.addOnName().trim());
        addOn.setDescription(request.description());
        addOn.setPrice(request.price());
        addOn.setActive(true);

        return toAddOnResponse(addOnRepository.save(addOn));
    }

    // Admin: edit an add-on
    @Transactional
    public AddOnResponse updateAddOn(Integer addOnId, AddOnRequest request) {
        PackageAddOn addOn = findAddOnOrThrow(addOnId);
        validateAddOnRequest(request);

        addOn.setAddOnName(request.addOnName().trim());
        addOn.setDescription(request.description());
        addOn.setPrice(request.price());

        return toAddOnResponse(addOnRepository.save(addOn));
    }

    // Admin: delete add-on if unused, deactivate if used in non-pending quotations, block if pending
    @Transactional
    public Map<String, String> deleteOrDeactivateAddOn(Integer addOnId) {
        PackageAddOn addOn = findAddOnOrThrow(addOnId);

        if (quotationAddOnRepository.existsByPackageAddOnAddOnIdAndQuotationRequestStatus(
                addOnId, QuotationStatus.PENDING)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot delete or deactivate add-on with pending quotation requests.");
        }

        if (quotationAddOnRepository.existsByPackageAddOnAddOnId(addOnId)) {
            addOn.setActive(false);
            addOnRepository.save(addOn);
            return Map.of("action", "DEACTIVATED", "message", "Add-on has existing quotations and was deactivated.");
        }

        addOnRepository.delete(addOn);
        return Map.of("action", "DELETED", "message", "Add-on permanently deleted.");
    }

    private void validatePackageRequest(PackageRequest request, Integer excludePackageId) {
        if (request.packageName() == null || request.packageName().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Package name is required.");
        }
        if (request.packageTier() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Package tier is required.");
        }
        if (request.basePricePerStudent() == null
                || request.basePricePerStudent().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Base price per student must be greater than zero.");
        }
        if (request.printSheetCount() != null && request.printSheetCount() < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Print sheet count cannot be negative.");
        }

        String trimmedName = request.packageName().trim();
        boolean nameExists = (excludePackageId == null)
                ? packageRepository.existsByPackageNameIgnoreCase(trimmedName)
                : packageRepository.existsByPackageNameIgnoreCaseAndPackageIdNot(trimmedName, excludePackageId);

        if (nameExists) {
            throw new ApiException(HttpStatus.CONFLICT, "Package name already exists.");
        }

        if (request.bulkDiscountPercent() != null) {
            if (request.bulkDiscountPercent().compareTo(BigDecimal.ZERO) < 0
                    || request.bulkDiscountPercent().compareTo(BigDecimal.valueOf(100)) > 0) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Bulk discount percent must be between 0 and 100.");
            }
            if (request.bulkDiscountPercent().compareTo(BigDecimal.ZERO) > 0
                    && (request.bulkMinHeadcount() == null || request.bulkMinHeadcount() <= 0)) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "Bulk minimum headcount must be greater than zero when a discount is set.");
            }
        }
    }

    private void validateAddOnRequest(AddOnRequest request) {
        if (request.addOnName() == null || request.addOnName().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Add-on name is required.");
        }
        if (request.price() == null || request.price().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Add-on price must be greater than zero.");
        }
    }

    private void applyPackageFields(PhotographyPackage pkg, PackageRequest request) {
        pkg.setPackageName(request.packageName().trim());
        pkg.setPackageTier(request.packageTier());
        pkg.setDescription(request.description());
        pkg.setInclusions(request.inclusions());
        pkg.setPrintSheetCount(request.printSheetCount());
        pkg.setSizeSpecification(request.sizeSpecification());
        pkg.setBasePricePerStudent(request.basePricePerStudent());
        pkg.setBulkMinHeadcount(request.bulkMinHeadcount());
        pkg.setBulkDiscountPercent(
                request.bulkDiscountPercent() != null ? request.bulkDiscountPercent() : BigDecimal.ZERO);
    }

    private PhotographyPackage findPackageOrThrow(Integer packageId) {
        return packageRepository.findById(packageId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Photography package not found."));
    }

    private PackageAddOn findAddOnOrThrow(Integer addOnId) {
        return addOnRepository.findById(addOnId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Package add-on not found."));
    }

    private PackageResponse toPackageResponse(PhotographyPackage pkg, boolean activeAddOnsOnly) {
        List<PackageAddOn> addOns = activeAddOnsOnly
                ? addOnRepository.findByPhotographyPackagePackageIdAndIsActiveTrueOrderByAddOnIdAsc(pkg.getPackageId())
                : addOnRepository.findByPhotographyPackagePackageIdOrderByAddOnIdAsc(pkg.getPackageId());

        List<AddOnResponse> addOnResponses = addOns.stream()
                .map(this::toAddOnResponse)
                .toList();

        return new PackageResponse(
                pkg.getPackageId(),
                pkg.getPackageName(),
                pkg.getPackageTier(),
                pkg.getDescription(),
                pkg.getInclusions(),
                pkg.getPrintSheetCount(),
                pkg.getSizeSpecification(),
                pkg.getBasePricePerStudent(),
                pkg.getBulkMinHeadcount(),
                pkg.getBulkDiscountPercent(),
                pkg.isActive(),
                (int) quotationRepository.countByPhotographyPackagePackageIdAndStatus(
                        pkg.getPackageId(), QuotationStatus.PENDING),
                addOnResponses
        );
    }

    private AddOnResponse toAddOnResponse(PackageAddOn addOn) {
        return new AddOnResponse(
                addOn.getAddOnId(),
                addOn.getPhotographyPackage().getPackageId(),
                addOn.getAddOnName(),
                addOn.getDescription(),
                addOn.getPrice(),
                addOn.isActive(),
                (int) quotationAddOnRepository.countByPackageAddOnAddOnIdAndQuotationRequestStatus(
                        addOn.getAddOnId(), QuotationStatus.PENDING)
        );
    }
}