package com.citucss.jbphoto.Controller;

import com.citucss.jbphoto.Dto.BookingRequest;
import com.citucss.jbphoto.Dto.BookingTrackResponse;
import com.citucss.jbphoto.Service.BookingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    private final BookingService bookingService;

    public BookingController(BookingService bookingService) { this.bookingService = bookingService; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingTrackResponse submit(@Valid @RequestBody BookingRequest request) {
        return bookingService.submit(request);
    }

    @GetMapping("/track/{referenceCode}")
    public BookingTrackResponse track(@PathVariable String referenceCode) {
        return bookingService.track(referenceCode);
    }
}