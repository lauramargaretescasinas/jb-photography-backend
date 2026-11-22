package com.citucss.jbphoto.Dto;

import com.citucss.jbphoto.Enums.PrintOrderStatus;
import com.citucss.jbphoto.Enums.PrintType;
import java.math.BigDecimal;
import java.time.LocalDateTime;

// Public view: intentionally has no name, contact number, or instructions.
public record PrintOrderTrackResponse(
        String referenceCode,
        PrintType printType,
        String materialName,
        BigDecimal widthFt,
        BigDecimal heightFt,
        Integer quantity,
        BigDecimal totalPrice,
        PrintOrderStatus status,
        LocalDateTime orderedAt) {}
