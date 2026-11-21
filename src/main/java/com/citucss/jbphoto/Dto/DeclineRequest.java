package com.citucss.jbphoto.Dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DeclineRequest(
        @NotBlank(message = "Remarks are required when declining")
        @Size(max = 255, message = "Remarks are too long") String remarks) {}