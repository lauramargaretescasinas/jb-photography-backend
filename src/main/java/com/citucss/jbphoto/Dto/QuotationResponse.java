package com.citucss.jbphoto.Dto;

import com.citucss.jbphoto.Enums.QuotationStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import com.citucss.jbphoto.Enums.PackageTier;

/**
 * Full quotation details for the ADMIN side only.
 * Clients get {@link QuotationTrackResponse}, which hides contact details and admin remarks.
 */
public record QuotationResponse(
        Integer quotationId,
        String referenceCode,
        String clientName,
        String organization,
        String contactNumber,
        String email,
        String packageName,
        PackageTier packageTier,
        Integer packageId,
        Integer headcount,
        BigDecimal subtotal,
        BigDecimal discountAmount,
        BigDecimal estimatedTotal,
        BigDecimal finalPrice,
        String clientNotes,
        String remarks,
        QuotationStatus status,
        String handledByName,
        LocalDateTime submittedAt,
        List<QuotationAddOnResponse> addOns) {}