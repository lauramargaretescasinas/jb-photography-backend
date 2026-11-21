package com.citucss.jbphoto.Controller;

import com.citucss.jbphoto.Dto.SlotResponse;
import com.citucss.jbphoto.Service.TimeSlotService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/slots")
public class SlotController {
    private final TimeSlotService slotService;

    public SlotController(TimeSlotService slotService) { this.slotService = slotService; }

    @GetMapping("/dates")
    public List<LocalDate> openDates() { return slotService.getOpenDates(); }

    @GetMapping
    public List<SlotResponse> openSlots(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return slotService.getOpenSlots(date);
    }
}