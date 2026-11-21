package com.citucss.jbphoto.Controller;

import com.citucss.jbphoto.Dto.BookingAdminResponse;
import com.citucss.jbphoto.Dto.DeclineRequest;
import com.citucss.jbphoto.Enums.BookingStatus;
import com.citucss.jbphoto.Service.BookingService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/bookings")
public class AdminBookingController {
    private final BookingService bookingService;

    public AdminBookingController(BookingService bookingService) { this.bookingService = bookingService; }

    @GetMapping
    public List<BookingAdminResponse> list(@RequestParam(required = false) BookingStatus status) {
        return bookingService.list(status);
    }

    // TEMPORARY: adminId comes from the URL until admin login is built
    @PutMapping("/{referenceCode}/confirm")
    public BookingAdminResponse confirm(@PathVariable String referenceCode, @RequestParam Integer adminId) {
        return bookingService.confirm(referenceCode, adminId);
    }

    @PutMapping("/{referenceCode}/decline")
    public BookingAdminResponse decline(@PathVariable String referenceCode, @RequestParam Integer adminId,
                                        @Valid @RequestBody DeclineRequest request) {
        return bookingService.decline(referenceCode, request.remarks(), adminId);
    }
}