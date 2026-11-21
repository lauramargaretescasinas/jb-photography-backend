package com.citucss.jbphoto.Dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record AddOnRequest(
        @NotBlank(message = "Add-on name is required") String addOnName,
        String description,
        @NotNull(message = "Price is required") @Positive(message = "Price must be positive") BigDecimal price) {}
