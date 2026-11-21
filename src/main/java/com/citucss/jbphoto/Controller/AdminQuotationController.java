package com.citucss.jbphoto.Controller;

import com.citucss.jbphoto.Dto.QuotationResponse;
import com.citucss.jbphoto.Dto.QuotationReviewRequest;
import com.citucss.jbphoto.Enums.QuotationStatus;
import com.citucss.jbphoto.Exceptions.ApiException;
import com.citucss.jbphoto.Service.QuotationService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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

    @GetMapping
    public List<QuotationResponse> getAllQuotations(
            @RequestParam(required = false) QuotationStatus status) {
        return quotationService.getAllQuotations(status);
    }

    @GetMapping("/{id}")
    public QuotationResponse getQuotationById(@PathVariable Integer id) {
        return quotationService.getQuotationById(id);
    }

    @PutMapping("/{id}/review")
    public QuotationResponse reviewQuotation(
            @PathVariable Integer id,
            @Valid @RequestBody QuotationReviewRequest request,
            HttpSession session) {
        Integer adminId = (Integer) session.getAttribute(AdminAuthController.SESSION_KEY);
        if (adminId == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Admin login required.");
        }
        return quotationService.reviewQuotation(id, request, adminId);
    }
}