package com.citucss.jbphoto.Controller;

import com.citucss.jbphoto.Dto.PrintOrderRequest;
import com.citucss.jbphoto.Dto.PrintOrderTrackResponse;
import com.citucss.jbphoto.Service.PrintOrderService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/print-orders")
public class PrintOrderController {
    private final PrintOrderService orderService;

    public PrintOrderController(PrintOrderService orderService) {
        this.orderService = orderService;
    }

    // multipart/form-data; fields are validated in the service so errors use the standard {"error": ...} shape
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public PrintOrderTrackResponse submit(
            @RequestParam(required = false) String clientName,
            @RequestParam(required = false) String contactNumber,
            @RequestParam(required = false) Integer materialId,
            @RequestParam(required = false) BigDecimal widthFt,
            @RequestParam(required = false) BigDecimal heightFt,
            @RequestParam(required = false) Integer quantity,
            @RequestParam(required = false) String specialInstructions,
            @RequestParam(value = "artwork", required = false) MultipartFile artwork) {
        PrintOrderRequest request = new PrintOrderRequest(clientName, contactNumber, materialId,
                widthFt, heightFt, quantity, specialInstructions);
        return orderService.submit(request, artwork);
    }

    @GetMapping("/track/{referenceCode}")
    public PrintOrderTrackResponse track(@PathVariable String referenceCode) {
        return orderService.track(referenceCode);
    }
}
