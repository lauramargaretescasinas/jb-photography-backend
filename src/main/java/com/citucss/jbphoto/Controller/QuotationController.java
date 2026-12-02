package com.citucss.jbphoto.Controller;

import com.citucss.jbphoto.Dto.QuotationSubmitRequest;
import com.citucss.jbphoto.Dto.QuotationTrackResponse;
import com.citucss.jbphoto.Service.QuotationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/quotations")
public class QuotationController {

    private final QuotationService quotationService;

    public QuotationController(QuotationService quotationService) {
        this.quotationService = quotationService;
    }

    // Client: submit a quotation request
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public QuotationTrackResponse submitQuotation(@Valid @RequestBody QuotationSubmitRequest request) {
        return quotationService.submitQuotation(request);
    }

    // Client: track by Q- code. Shows the final price and canBook once the status is Quoted.
    @GetMapping("/track/{referenceCode}")
    public QuotationTrackResponse trackQuotation(@PathVariable String referenceCode) {
        return quotationService.trackQuotation(referenceCode);
    }
}