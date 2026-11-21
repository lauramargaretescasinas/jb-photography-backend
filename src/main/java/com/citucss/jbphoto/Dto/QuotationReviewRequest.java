package com.citucss.jbphoto.Dto;

import com.citucss.jbphoto.Enums.QuotationStatus;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record QuotationReviewRequest(
        @NotNull(message = "Status is required") QuotationStatus status,
        BigDecimal finalPrice,
        String remarks) {}
