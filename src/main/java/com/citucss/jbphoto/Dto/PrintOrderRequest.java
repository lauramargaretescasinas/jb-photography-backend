package com.citucss.jbphoto.Dto;

import java.math.BigDecimal;

// Built by PrintOrderController from the multipart form fields; validated in PrintOrderService.
public record PrintOrderRequest(
        String clientName,
        String contactNumber,
        Integer materialId,
        BigDecimal widthFt,
        BigDecimal heightFt,
        Integer quantity,
        String specialInstructions) {}
