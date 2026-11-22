package com.citucss.jbphoto.Dto;

import com.citucss.jbphoto.Enums.PrintOrderStatus;
import com.citucss.jbphoto.Enums.PrintType;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PrintOrderAdminResponse(
        Integer printOrderId,
        String referenceCode,
        String clientName,
        String contactNumber,
        Integer materialId,
        String materialName,
        PrintType printType,
        BigDecimal widthFt,
        BigDecimal heightFt,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal totalPrice,
        String specialInstructions,
        String artworkUrl,
        PrintOrderStatus status,
        String processedByName,
        LocalDateTime orderedAt) {}
