package com.citucss.jbphoto.Dto;

import com.citucss.jbphoto.Enums.SlotStatus;
import java.time.LocalDate;
import java.time.LocalTime;

public record SlotResponse(int id, LocalDate slotDate, LocalTime startTime,
                           LocalTime endTime, SlotStatus status) {}