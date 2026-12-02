package com.citucss.jbphoto.Controller;

import com.citucss.jbphoto.Dto.QuotationResponse;
import com.citucss.jbphoto.Dto.QuotationReviewRequest;
import com.citucss.jbphoto.Enums.QuotationStatus;
import com.citucss.jbphoto.Service.QuotationService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/quotations")
public class AdminQuotationController {

    private final QuotationService quotationService;

    public AdminQuotationController(QuotationService quotationService) {
        this.quotationService = quotationService;
    }

    // List quotation requests, optionally filtered: GET /api/admin/quotations?status=PENDING
    @GetMapping
    public List<QuotationResponse> getAllQuotations(
            @RequestParam(required = false) QuotationStatus status) {
        return quotationService.getAllQuotations(status);
    }

    // Lookup by Q- code (used to check the code a client typed into a booking form):
    // GET /api/admin/quotations/by-code/Q-0001
    @GetMapping("/by-code/{referenceCode}")
    public QuotationResponse getQuotationByReferenceCode(@PathVariable String referenceCode) {
        return quotationService.getQuotationByReferenceCode(referenceCode);
    }

    // View one quotation request: GET /api/admin/quotations/1
    @GetMapping("/{id}")
    public QuotationResponse getQuotationById(@PathVariable Integer id) {
        return quotationService.getQuotationById(id);
    }

    // Update the status in order (PENDING -> QUOTED -> CLOSED): PUT /api/admin/quotations/1/review
    @PutMapping("/{id}/review")
    public QuotationResponse reviewQuotation(
            @PathVariable Integer id,
            @Valid @RequestBody QuotationReviewRequest request,
            HttpSession session) {
        Integer adminId = AdminGuard.requireAdmin(session);
        return quotationService.reviewQuotation(id, request, adminId);
    }
}