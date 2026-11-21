package com.citucss.jbphoto.Service;

import com.citucss.jbphoto.Dto.BookingAdminResponse;
import com.citucss.jbphoto.Dto.BookingRequest;
import com.citucss.jbphoto.Dto.BookingTrackResponse;
import com.citucss.jbphoto.Entity.Admin;
import com.citucss.jbphoto.Entity.Booking;
import com.citucss.jbphoto.Entity.TimeSlot;
import com.citucss.jbphoto.Enums.BookingStatus;
import com.citucss.jbphoto.Enums.BookingType;
import com.citucss.jbphoto.Enums.SlotStatus;
import com.citucss.jbphoto.Exceptions.ApiException;
import com.citucss.jbphoto.Repository.AdminRepository;
import com.citucss.jbphoto.Repository.BookingRepository;
import com.citucss.jbphoto.Repository.TimeSlotRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BookingService {
    private final BookingRepository bookingRepo;
    private final TimeSlotRepository slotRepo;
    private final AdminRepository adminRepo;

    public BookingService(BookingRepository bookingRepo, TimeSlotRepository slotRepo, AdminRepository adminRepo) {
        this.bookingRepo = bookingRepo;
        this.slotRepo = slotRepo;
        this.adminRepo = adminRepo;
    }

    // UC-01 Submit Booking Request
    @Transactional
    public BookingTrackResponse submit(BookingRequest req) {
        String venue = req.venueDetails() == null ? null : req.venueDetails().trim();
        if (req.bookingType() == BookingType.SCHOOL_EVENT && (venue == null || venue.isEmpty())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Venue details are required for school event coverage.");
        }

        // Lock the slot row so two clients cannot take it at the same time
        TimeSlot slot = slotRepo.findByIdForUpdate(req.slotId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Time slot not found."));
        if (slot.getStatus() != SlotStatus.OPEN || TimeSlotService.isPast(slot.getSlotDate(), slot.getStartTime())) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "That time slot is no longer available. Please choose another one.");
        }

        Booking booking = new Booking();
        booking.setClientName(req.clientName().trim());
        booking.setContactNumber(req.contactNumber().trim());
        booking.setBookingType(req.bookingType());
        booking.setVenueDetails(venue == null || venue.isEmpty() ? null : venue);
        booking.setStatus(BookingStatus.PENDING);
        booking.setSlot(slot);
        booking.setReferenceCode(ReferenceCodeUtil.temp());
        booking = bookingRepo.save(booking);

        booking.setReferenceCode(ReferenceCodeUtil.format("BK", booking.getId()));
        slot.setStatus(SlotStatus.HELD);
        return toTrackResponse(booking);
    }

    // UC-02 Track Booking Status
    @Transactional(readOnly = true)
    public BookingTrackResponse track(String referenceCode) {
        return toTrackResponse(findByCode(referenceCode));
    }

    // Admin list (UC-04 step 2)
    @Transactional(readOnly = true)
    public List<BookingAdminResponse> list(BookingStatus status) {
        List<Booking> bookings = (status == null)
                ? bookingRepo.findAllByOrderByCreatedAtDesc()
                : bookingRepo.findByStatusOrderByCreatedAtDesc(status);
        return bookings.stream().map(this::toAdminResponse).toList();
    }

    // UC-04 Confirm
    @Transactional
    public BookingAdminResponse confirm(String referenceCode, Integer adminId) {
        Admin admin = findAdmin(adminId);
        Booking booking = findByCode(referenceCode);
        assertPending(booking);

        TimeSlot slot = slotRepo.findByIdForUpdate(booking.getSlot().getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Time slot not found."));
        if (slot.getStatus() != SlotStatus.HELD
                || TimeSlotService.isPast(slot.getSlotDate(), slot.getStartTime())) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "The time slot is no longer available. Please decline this request.");
        }

        slot.setStatus(SlotStatus.BOOKED);
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setHandledBy(admin);
        return toAdminResponse(booking);
    }

    // UC-04 Decline
    @Transactional
    public BookingAdminResponse decline(String referenceCode, String remarks, Integer adminId) {
        if (remarks == null || remarks.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Remarks are required when declining.");
        }
        Admin admin = findAdmin(adminId);
        Booking booking = findByCode(referenceCode);
        assertPending(booking);

        TimeSlot slot = slotRepo.findByIdForUpdate(booking.getSlot().getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Time slot not found."));
        slot.setStatus(SlotStatus.OPEN);
        booking.setStatus(BookingStatus.DECLINED);
        booking.setRemarks(remarks.trim());
        booking.setHandledBy(admin);
        return toAdminResponse(booking);
    }

    // ---------- helpers ----------

    private void assertPending(Booking booking) {
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "This booking is already " + booking.getStatus() + " and cannot be changed.");
        }
    }

    private Booking findByCode(String referenceCode) {
        String code = referenceCode == null ? "" : referenceCode.trim().toUpperCase();
        if (!code.matches("^BK-\\d{4,}$")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid reference code format (example: BK-0012).");
        }
        return bookingRepo.findByReferenceCode(code)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
                        "Booking not found. Please check your reference code."));
    }

    private Admin findAdmin(Integer adminId) {
        if (adminId == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Admin is required.");
        }
        return adminRepo.findById(adminId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Admin not found."));
    }

    private BookingTrackResponse toTrackResponse(Booking b) {
        TimeSlot s = b.getSlot();
        return new BookingTrackResponse(b.getReferenceCode(), b.getBookingType(), s.getSlotDate(),
                s.getStartTime(), s.getEndTime(), b.getVenueDetails(), b.getStatus());
    }

    private BookingAdminResponse toAdminResponse(Booking b) {
        TimeSlot s = b.getSlot();
        return new BookingAdminResponse(b.getId(), b.getReferenceCode(), b.getClientName(), b.getContactNumber(),
                b.getBookingType(), b.getVenueDetails(), b.getStatus(), b.getRemarks(), s.getId(),
                s.getSlotDate(), s.getStartTime(), s.getEndTime(),
                b.getHandledBy() == null ? null : b.getHandledBy().getFullName(), b.getCreatedAt());
    }
}