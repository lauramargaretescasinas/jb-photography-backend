package com.citucss.jbphoto.Dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

public record EstimateRequest(
        @NotNull(message = "Package ID is required") Integer packageId,
        @NotNull(message = "Headcount is required") @Positive(message = "Headcount must be positive") Integer headcount,
        List<Integer> addOnIds) {}
