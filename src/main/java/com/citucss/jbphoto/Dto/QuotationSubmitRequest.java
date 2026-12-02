package com.citucss.jbphoto.Dto;

import jakarta.validation.constraints.*;

import java.util.List;

public record QuotationSubmitRequest(
        @NotNull(message = "Package ID is required") Integer packageId,
        @NotNull(message = "Headcount is required") @Positive(message = "Headcount must be positive")
        @Max(value = 100, message = "Headcount cannot exceed 100") Integer headcount,
        List<Integer> addOnIds,
        @NotBlank(message = "Client name is required")
        @Size(max = 100, message = "Client name must be 100 characters or less") String clientName,
        @Size(max = 255, message = "Organization must be 255 characters or less") String organization,
        @NotBlank(message = "Contact number is required")
        @Size(max = 20, message = "Contact number must be 20 characters or less") String contactNumber,
        @Email(message = "Invalid email format")
        @Size(max = 255, message = "Email must be 255 characters or less") String email,
        // The client's own notes (renamed from "remarks", which is now admin-only)
        String clientNotes) {}