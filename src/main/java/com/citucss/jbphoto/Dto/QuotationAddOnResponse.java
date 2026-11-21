package com.citucss.jbphoto.Dto;

import java.math.BigDecimal;

public record QuotationAddOnResponse(
        Integer addOnId,
        String addOnName,
        BigDecimal priceAtQuotation

) {}