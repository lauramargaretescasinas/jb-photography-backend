package com.citucss.jbphoto.Dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

public record QuotationSubmitRequest(
        @NotNull(message = "Package ID is required") Integer packageId,
        @NotNull(message = "Headcount is required") @Positive(message = "Headcount must be positive") Integer headcount,
        List<Integer> addOnIds,
        @NotBlank(message = "Client name is required") String clientName,
        String organization,
        @NotBlank(message = "Contact number is required") String contactNumber,
        @Email(message = "Invalid email format") String email,
        String remarks) {}
