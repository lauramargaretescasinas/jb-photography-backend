package com.citucss.jbphoto.Service;

import com.citucss.jbphoto.Dto.BookingAdminResponse;
import com.citucss.jbphoto.Dto.BookingRequest;
import com.citucss.jbphoto.Dto.BookingTrackResponse;
import com.citucss.jbphoto.Entity.Admin;
import com.citucss.jbphoto.Entity.Booking;
import com.citucss.jbphoto.Entity.ServiceRecord;
import com.citucss.jbphoto.Entity.TimeSlot;
import com.citucss.jbphoto.Enums.BookingStatus;
import com.citucss.jbphoto.Enums.BookingType;
import com.citucss.jbphoto.Enums.ServiceType;
import com.citucss.jbphoto.Enums.SlotStatus;
import com.citucss.jbphoto.Exceptions.ApiException;
import com.citucss.jbphoto.Repository.AdminRepository;
import com.citucss.jbphoto.Repository.BookingRepository;
import com.citucss.jbphoto.Repository.ServiceRecordRepository;
import com.citucss.jbphoto.Repository.TimeSlotRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BookingService {
    private static final int MAX_PENDING_PER_CONTACT = 3;

    private final BookingRepository bookingRepo;
    private final ServiceRecordRepository serviceRepo;
    private final TimeSlotRepository slotRepo;
    private final AdminRepository adminRepo;

    public BookingService(BookingRepository bookingRepo, ServiceRecordRepository serviceRepo,
                          TimeSlotRepository slotRepo, AdminRepository adminRepo) {
        this.bookingRepo = bookingRepo;
        this.serviceRepo = serviceRepo;
        this.slotRepo = slotRepo;
        this.adminRepo = adminRepo;
    }

    private String clean(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    // UC-01 Submit Booking Request
    @Transactional
    public BookingTrackResponse submit(BookingRequest req) {
        String notes = clean(req.clientNotes());
        String quotationCode = clean(req.quotationRefCode());
        if (quotationCode != null) quotationCode = quotationCode.toUpperCase();

        if (req.bookingType() == BookingType.REFER_TO_QUOTED_PACKAGE) {
            if (quotationCode == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Quotation reference code is required when booking a quoted package.");
            }
            // Format check only. It is never looked up in the quotation table (Objective 2).
            if (!quotationCode.matches("^Q-\\d{4,}$")) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Invalid quotation reference code format (example: Q-0012).");
            }
            notes = null;
        } else {
            if (notes == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Please add notes about your shoot (venue, number of people, what you want photographed).");
            }
            quotationCode = null;
        }

        // Stops one person from holding every slot
        String contact = req.contactNumber().trim();
        if (bookingRepo.countByContactAndStatus(contact, BookingStatus.PENDING) >= MAX_PENDING_PER_CONTACT) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "You already have " + MAX_PENDING_PER_CONTACT
                            + " pending booking requests. Please wait for the studio to review them.");
        }

        // Lock the slot row so two clients cannot take it at the same time
        TimeSlot slot = slotRepo.findByIdForUpdate(req.slotId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Time slot not found."));
        if (slot.getStatus() != SlotStatus.OPEN || TimeSlotService.isPast(slot.getSlotDate(), slot.getStartTime())) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "That time slot is no longer available. Please choose another one.");
        }

        // 1. The shared service row. The type is set here and only here.
        ServiceRecord service = new ServiceRecord();
        service.setServiceType(ServiceType.BOOKING);
        service.setClientName(req.clientName().trim());
        service.setContactNumber(contact);
        service = serviceRepo.save(service);

        // 2. The booking that belongs to it
        Booking booking = new Booking();
        booking.setService(service);
        booking.setBookingType(req.bookingType());
        booking.setClientNotes(notes);
        booking.setQuotationRefCode(quotationCode);
        booking.setStatus(BookingStatus.PENDING);
        booking.setSlot(slot);
        booking.setReferenceCode(ReferenceCodeUtil.temp());
        booking = bookingRepo.save(booking);

        // 3. The real code comes from the booking's own id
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
                ? bookingRepo.findAllByOrderByServiceCreatedAtDesc()
                : bookingRepo.findByStatusOrderByServiceCreatedAtDesc(status);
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
        booking.getService().setHandledBy(admin);
        return toAdminResponse(booking);
    }

    // UC-04 Decline
    @Transactional
    public BookingAdminResponse decline(String referenceCode, String remarks, Integer adminId) {
        if (remarks == null || remarks.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Remarks are required when declining.");
        }

        if (remarks.trim().length() > 255) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Remarks must be 255 characters or less.");
        }

        Admin admin = findAdmin(adminId);
        Booking booking = findByCode(referenceCode);
        assertPending(booking);

        TimeSlot slot = slotRepo.findByIdForUpdate(booking.getSlot().getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Time slot not found."));
        slot.setStatus(SlotStatus.OPEN);
        booking.setStatus(BookingStatus.DECLINED);
        booking.getService().setRemarks(remarks.trim());
        booking.getService().setHandledBy(admin);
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
                s.getStartTime(), s.getEndTime(), b.getClientNotes(), b.getQuotationRefCode(), b.getStatus());
    }

    private BookingAdminResponse toAdminResponse(Booking b) {
        TimeSlot s = b.getSlot();
        ServiceRecord sv = b.getService();
        return new BookingAdminResponse(b.getId(), b.getReferenceCode(), sv.getClientName(), sv.getContactNumber(),
                b.getBookingType(), b.getClientNotes(), b.getQuotationRefCode(), b.getStatus(), sv.getRemarks(), s.getId(),
                s.getSlotDate(), s.getStartTime(), s.getEndTime(),
                sv.getHandledBy() == null ? null : sv.getHandledBy().getFullName(), sv.getCreatedAt());
    }
}