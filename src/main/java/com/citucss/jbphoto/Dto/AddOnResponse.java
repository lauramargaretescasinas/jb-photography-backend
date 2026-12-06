package com.citucss.jbphoto.Dto;

import java.math.BigDecimal;

public record AddOnResponse(
        Integer addOnId,
        Integer packageId,
        String addOnName,
        String description,
        BigDecimal price,
        boolean isActive,
        int pendingQuotations) {}
