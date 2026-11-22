package com.citucss.jbphoto.Dto;

import com.citucss.jbphoto.Enums.PrintType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record PrintMaterialRequest(
        @NotNull(message = "Print type is required") PrintType printType,
        @NotBlank(message = "Material name is required")
        @Size(max = 255, message = "Material name is too long") String materialName,
        String specification,
        @Size(max = 30, message = "Unit of measure is too long") String unitOfMeasure,
        @NotNull(message = "Unit price is required")
        @Positive(message = "Unit price must be greater than zero") BigDecimal unitPrice,
        BigDecimal minCharge,
        BigDecimal minWidthFt,
        BigDecimal maxWidthFt,
        BigDecimal minHeightFt,
        BigDecimal maxHeightFt,
        Integer stockQuantity) {}
