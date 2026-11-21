package com.citucss.jbphoto.Controller;

import com.citucss.jbphoto.Dto.SlotRequest;
import com.citucss.jbphoto.Dto.SlotResponse;
import com.citucss.jbphoto.Service.TimeSlotService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/slots")
public class AdminSlotController {
    private final TimeSlotService slotService;

    public AdminSlotController(TimeSlotService slotService) { this.slotService = slotService; }

    @GetMapping
    public List<SlotResponse> all() { return slotService.getAll(); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SlotResponse create(@Valid @RequestBody SlotRequest request) { return slotService.create(request); }

    @PutMapping("/{id}")
    public SlotResponse update(@PathVariable int id, @Valid @RequestBody SlotRequest request) {
        return slotService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable int id) { slotService.delete(id); }

    @PutMapping("/{id}/block")
    public SlotResponse block(@PathVariable int id) { return slotService.setBlocked(id, true); }

    @PutMapping("/{id}/unblock")
    public SlotResponse unblock(@PathVariable int id) { return slotService.setBlocked(id, false); }
}