package com.citucss.jbphoto.Dto;

import java.math.BigDecimal;

public record EstimateResponse(
        BigDecimal baseTotal,
        BigDecimal addOnsTotal,
        BigDecimal subtotal,
        BigDecimal discountAmount,
        BigDecimal estimatedTotal,
        boolean bulkDiscountApplied) {}
