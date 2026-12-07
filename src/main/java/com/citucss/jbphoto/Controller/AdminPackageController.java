package com.citucss.jbphoto.Controller;

import com.citucss.jbphoto.Dto.AddOnRequest;
import com.citucss.jbphoto.Dto.AddOnResponse;
import com.citucss.jbphoto.Dto.PackageRequest;
import com.citucss.jbphoto.Dto.PackageResponse;
import com.citucss.jbphoto.Service.PackageService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/packages")
public class AdminPackageController {

    private final PackageService packageService;

    public AdminPackageController(PackageService packageService) {
        this.packageService = packageService;
    }

    @GetMapping
    public List<PackageResponse> getAllPackages() {
        return packageService.getAllPackagesForAdmin();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PackageResponse createPackage(@Valid @RequestBody PackageRequest request) {
        return packageService.createPackage(request);
    }

    @PutMapping("/{id}")
    public PackageResponse updatePackage(
            @PathVariable Integer id,
            @Valid @RequestBody PackageRequest request) {
        return packageService.updatePackage(id, request);
    }

    @DeleteMapping("/{id}")
    public Map<String, String> deletePackage(@PathVariable Integer id) {
        return packageService.deleteOrDeactivatePackage(id);
    }

    @PostMapping("/{packageId}/add-ons")
    @ResponseStatus(HttpStatus.CREATED)
    public AddOnResponse createAddOn(
            @PathVariable Integer packageId,
            @Valid @RequestBody AddOnRequest request) {
        return packageService.createAddOn(packageId, request);
    }

    @PutMapping("/add-ons/{addOnId}")
    public AddOnResponse updateAddOn(
            @PathVariable Integer addOnId,
            @Valid @RequestBody AddOnRequest request) {
        return packageService.updateAddOn(addOnId, request);
    }

    @DeleteMapping("/add-ons/{addOnId}")
    public Map<String, String> deleteAddOn(@PathVariable Integer addOnId) {
        return packageService.deleteOrDeactivateAddOn(addOnId);
    }

    @PutMapping("/{id}/reactivate")
    public PackageResponse reactivatePackage(@PathVariable Integer id) {
        return packageService.reactivatePackage(id);
    }

    @PutMapping("/add-ons/{addOnId}/reactivate")
    public AddOnResponse reactivateAddOn(@PathVariable Integer addOnId) {
        return packageService.reactivateAddOn(addOnId);
    }

    @PutMapping("/{id}/deactivate")
    public PackageResponse deactivatePackage(@PathVariable Integer id) {
        return packageService.deactivatePackage(id);
    }

    @PutMapping("/add-ons/{addOnId}/deactivate")
    public AddOnResponse deactivateAddOn(@PathVariable Integer addOnId) {
        return packageService.deactivateAddOn(addOnId);
    }
}