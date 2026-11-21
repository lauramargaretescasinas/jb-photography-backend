package com.citucss.jbphoto.Dto;

import com.citucss.jbphoto.Enums.PackageTier;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record PackageRequest(
        @NotBlank(message = "Package name is required") String packageName,
        @NotNull(message = "Package tier is required") PackageTier packageTier,
        String description,
        String inclusions,
        Integer printSheetCount,
        String sizeSpecification,
        @NotNull(message = "Base price is required") @Positive(message = "Base price must be positive") BigDecimal basePricePerStudent,
        Integer bulkMinHeadcount,
        BigDecimal bulkDiscountPercent) {}
