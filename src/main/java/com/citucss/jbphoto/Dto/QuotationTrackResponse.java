package com.citucss.jbphoto.Dto;

import com.citucss.jbphoto.Enums.QuotationStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import com.citucss.jbphoto.Enums.PackageTier;

/**
 * What the CLIENT sees after submitting or tracking a quotation by its Q- code.
 * It never includes the contact number, email, or the admin-only remarks.
 */
public record QuotationTrackResponse(
        String referenceCode,
        String clientName,
        String organization,
        String packageName,
        PackageTier packageTier,
        Integer headcount,
        BigDecimal subtotal,
        BigDecimal discountAmount,
        // The system's estimate at submission time. Label it "Estimated total" on the page.
        BigDecimal estimatedTotal,
        // The price confirmed by the studio. Empty until Quoted. Label it "Final price".
        BigDecimal finalPrice,
        String clientNotes,
        QuotationStatus status,
        // True only while the status is Quoted, so the page can show the booking link.
        // It is false once the request is Closed.
        boolean canBook,
        LocalDateTime submittedAt,
        List<QuotationAddOnResponse> addOns) {}