package com.citucss.jbphoto.Dto;

import com.citucss.jbphoto.Enums.PrintOrderStatus;
import jakarta.validation.constraints.NotNull;

public record PrintStatusRequest(
        @NotNull(message = "Status is required") PrintOrderStatus status) {}
