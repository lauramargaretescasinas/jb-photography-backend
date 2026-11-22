package com.citucss.jbphoto.Dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record PrintQuoteRequest(
        @NotNull(message = "Material ID is required") Integer materialId,
        BigDecimal widthFt,
        BigDecimal heightFt,
        @NotNull(message = "Quantity is required") @Positive(message = "Quantity must be positive") Integer quantity) {}
