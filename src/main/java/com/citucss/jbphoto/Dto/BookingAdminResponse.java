package com.citucss.jbphoto.Dto;

import com.citucss.jbphoto.Enums.BookingStatus;
import com.citucss.jbphoto.Enums.BookingType;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record BookingAdminResponse(int id, String referenceCode, String clientName, String contactNumber,
                                   BookingType bookingType, String venueDetails, String clientNotes,
                                   String quotationRefCode, BookingStatus status,
                                   String remarks, int slotId, LocalDate slotDate, LocalTime startTime,
                                   LocalTime endTime, String handledBy, LocalDateTime createdAt) {}