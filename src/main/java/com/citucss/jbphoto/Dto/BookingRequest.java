package com.citucss.jbphoto.Dto;

import com.citucss.jbphoto.Enums.BookingType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record BookingRequest(
        @NotBlank(message = "Client name is required")
        @Size(max = 100, message = "Client name is too long") String clientName,

        @NotBlank(message = "Contact number is required")
        @Pattern(regexp = "^[0-9+\\-\\s()]{7,20}$", message = "Enter a valid contact number") String contactNumber,

        @NotNull(message = "Booking type is required") BookingType bookingType,

        @Size(max = 255, message = "Venue details are too long") String venueDetails,

        @Size(max = 1000, message = "Client notes must be 1000 characters or less") String clientNotes,

        @Size(max = 20, message = "Quotation reference code is too long") String quotationRefCode,

        @NotNull(message = "Time slot is required") Integer slotId) {}