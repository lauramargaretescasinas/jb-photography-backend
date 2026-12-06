package com.citucss.jbphoto.Dto;

import com.citucss.jbphoto.Enums.PackageTier;
import java.math.BigDecimal;
import java.util.List;

public record PackageResponse(
        Integer packageId,
        String packageName,
        PackageTier packageTier,
        String description,
        String inclusions,
        Integer printSheetCount,
        String sizeSpecification,
        BigDecimal basePricePerStudent,
        Integer bulkMinHeadcount,
        BigDecimal bulkDiscountPercent,
        boolean isActive,
        int pendingQuotations,
        List<AddOnResponse> addOns) {}
