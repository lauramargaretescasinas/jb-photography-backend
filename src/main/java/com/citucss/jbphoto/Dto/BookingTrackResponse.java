package com.citucss.jbphoto.Dto;

import com.citucss.jbphoto.Enums.BookingStatus;
import com.citucss.jbphoto.Enums.BookingType;
import java.time.LocalDate;
import java.time.LocalTime;

public record BookingTrackResponse(String referenceCode, BookingType bookingType,
                                   LocalDate slotDate, LocalTime startTime, LocalTime endTime,
                                   String clientNotes, String quotationRefCode, BookingStatus status) {}