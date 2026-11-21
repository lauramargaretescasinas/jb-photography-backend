package com.citucss.jbphoto.Service;

import com.citucss.jbphoto.Dto.SlotRequest;
import com.citucss.jbphoto.Dto.SlotResponse;
import com.citucss.jbphoto.Entity.TimeSlot;
import com.citucss.jbphoto.Enums.SlotStatus;
import com.citucss.jbphoto.Exceptions.ApiException;
import com.citucss.jbphoto.Repository.BookingRepository;
import com.citucss.jbphoto.Repository.TimeSlotRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

@Service
public class TimeSlotService {
    public static final ZoneId ZONE = ZoneId.of("Asia/Manila");

    private final TimeSlotRepository slotRepo;
    private final BookingRepository bookingRepo;

    public TimeSlotService(TimeSlotRepository slotRepo, BookingRepository bookingRepo) {
        this.slotRepo = slotRepo;
        this.bookingRepo = bookingRepo;
    }

    public static boolean isPast(LocalDate date, LocalTime start) {
        return LocalDateTime.of(date, start).isBefore(LocalDateTime.now(ZONE));
    }

    // ---------- Client side (UC-03) ----------

    @Transactional(readOnly = true)
    public List<LocalDate> getOpenDates() {
        return slotRepo.findUpcomingByStatus(LocalDate.now(ZONE), SlotStatus.OPEN).stream()
                .filter(s -> !isPast(s.getSlotDate(), s.getStartTime()))
                .map(TimeSlot::getSlotDate)
                .distinct()
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SlotResponse> getOpenSlots(LocalDate date) {
        return slotRepo.findBySlotDateAndStatusOrderByStartTime(date, SlotStatus.OPEN).stream()
                .filter(s -> !isPast(s.getSlotDate(), s.getStartTime()))
                .map(this::toResponse)
                .toList();
    }

    // ---------- Admin side (slot management) ----------

    @Transactional(readOnly = true)
    public List<SlotResponse> getAll() {
        return slotRepo.findAllByOrderBySlotDateAscStartTimeAsc().stream().map(this::toResponse).toList();
    }

    @Transactional
    public SlotResponse create(SlotRequest req) {
        validate(req, -1);
        TimeSlot slot = new TimeSlot();
        slot.setSlotDate(req.slotDate());
        slot.setStartTime(req.startTime());
        slot.setEndTime(req.endTime());
        slot.setStatus(SlotStatus.OPEN);
        return toResponse(slotRepo.save(slot));
    }

    @Transactional
    public SlotResponse update(int id, SlotRequest req) {
        TimeSlot slot = find(id);
        assertEditable(slot);
        validate(req, id);
        slot.setSlotDate(req.slotDate());
        slot.setStartTime(req.startTime());
        slot.setEndTime(req.endTime());
        return toResponse(slotRepo.save(slot));
    }

    @Transactional
    public void delete(int id) {
        TimeSlot slot = find(id);
        assertEditable(slot);
        slotRepo.delete(slot);
    }

    @Transactional
    public SlotResponse setBlocked(int id, boolean blocked) {
        TimeSlot slot = slotRepo.findByIdForUpdate(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Time slot not found."));
        if (blocked) {
            if (slot.getStatus() != SlotStatus.OPEN) {
                throw new ApiException(HttpStatus.CONFLICT, "Only an Open slot can be blocked.");
            }
            slot.setStatus(SlotStatus.BLOCKED);
        } else {
            if (slot.getStatus() != SlotStatus.BLOCKED) {
                throw new ApiException(HttpStatus.CONFLICT, "Only a Blocked slot can be unblocked.");
            }
            slot.setStatus(SlotStatus.OPEN);
        }
        return toResponse(slot);
    }

    // ---------- helpers ----------

    private TimeSlot find(int id) {
        return slotRepo.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Time slot not found."));
    }

    private void assertEditable(TimeSlot slot) {
        if (slot.getStatus() == SlotStatus.HELD || slot.getStatus() == SlotStatus.BOOKED) {
            throw new ApiException(HttpStatus.CONFLICT, "A Held or Booked slot cannot be edited or deleted.");
        }
        if (bookingRepo.existsBySlotId(slot.getId())) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "This slot has booking records and cannot be edited or deleted. Block it instead.");
        }
    }

    private void validate(SlotRequest req, int excludeId) {
        if (!req.endTime().isAfter(req.startTime())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "End time must be after start time.");
        }
        if (isPast(req.slotDate(), req.startTime())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The slot cannot be in the past.");
        }
        if (slotRepo.countOverlaps(req.slotDate(), req.startTime(), req.endTime(), excludeId) > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "This slot overlaps an existing slot.");
        }
    }

    private SlotResponse toResponse(TimeSlot s) {
        return new SlotResponse(s.getId(), s.getSlotDate(), s.getStartTime(), s.getEndTime(), s.getStatus());
    }
}