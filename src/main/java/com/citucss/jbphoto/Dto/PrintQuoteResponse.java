package com.citucss.jbphoto.Dto;

import com.citucss.jbphoto.Enums.PrintType;
import java.math.BigDecimal;

public record PrintQuoteResponse(
        Integer materialId,
        String materialName,
        PrintType printType,
        BigDecimal areaSqFtPerPiece,
        BigDecimal rate,
        BigDecimal pricePerPiece,
        Integer quantity,
        BigDecimal totalPrice,
        boolean minimumChargeApplied) {}
