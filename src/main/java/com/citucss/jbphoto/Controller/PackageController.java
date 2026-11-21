package com.citucss.jbphoto.Controller;

import com.citucss.jbphoto.Dto.EstimateRequest;
import com.citucss.jbphoto.Dto.EstimateResponse;
import com.citucss.jbphoto.Dto.PackageResponse;
import com.citucss.jbphoto.Service.PackageService;
import com.citucss.jbphoto.Service.QuotationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/packages")
public class PackageController {

    private final PackageService packageService;
    private final QuotationService quotationService;

    public PackageController(PackageService packageService, QuotationService quotationService) {
        this.packageService = packageService;
        this.quotationService = quotationService;
    }

    @GetMapping
    public List<PackageResponse> getActivePackages() {
        return packageService.getActivePackages();
    }

    @GetMapping("/{id}")
    public PackageResponse getPackageById(@PathVariable Integer id) {
        return packageService.getActivePackageById(id);
    }

    @PostMapping("/estimate")
    public EstimateResponse estimateCost(@Valid @RequestBody EstimateRequest request) {
        return quotationService.calculateEstimate(request);
    }
}