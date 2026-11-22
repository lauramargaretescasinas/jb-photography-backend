package com.citucss.jbphoto.Dto;

import com.citucss.jbphoto.Enums.PrintType;
import java.math.BigDecimal;

public record PrintMaterialResponse(
        Integer materialId,
        PrintType printType,
        String materialName,
        String specification,
        String unitOfMeasure,
        BigDecimal unitPrice,
        BigDecimal minCharge,
        BigDecimal minWidthFt,
        BigDecimal maxWidthFt,
        BigDecimal minHeightFt,
        BigDecimal maxHeightFt,
        Integer stockQuantity,
        boolean active) {}
