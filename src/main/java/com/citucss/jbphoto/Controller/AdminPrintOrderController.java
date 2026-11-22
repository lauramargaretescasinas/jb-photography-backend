package com.citucss.jbphoto.Controller;

import com.citucss.jbphoto.Dto.PrintOrderAdminResponse;
import com.citucss.jbphoto.Dto.PrintStatusRequest;
import com.citucss.jbphoto.Enums.PrintOrderStatus;
import com.citucss.jbphoto.Service.PrintOrderService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/print-orders")
public class AdminPrintOrderController {
    private final PrintOrderService orderService;

    public AdminPrintOrderController(PrintOrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public List<PrintOrderAdminResponse> list(@RequestParam(required = false) PrintOrderStatus status,
                                              HttpSession session) {
        AdminGuard.requireAdmin(session);
        return orderService.list(status);
    }

    @GetMapping("/{referenceCode}")
    public PrintOrderAdminResponse get(@PathVariable String referenceCode, HttpSession session) {
        AdminGuard.requireAdmin(session);
        return orderService.get(referenceCode);
    }

    @GetMapping("/{referenceCode}/artwork")
    public ResponseEntity<Resource> artwork(@PathVariable String referenceCode, HttpSession session) {
        AdminGuard.requireAdmin(session);
        PrintOrderService.ArtworkFile file = orderService.getArtwork(referenceCode);
        return ResponseEntity.ok()
                .contentType(file.mediaType())
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                .header("X-Content-Type-Options", "nosniff")
                .body(file.resource());
    }

    @PutMapping("/{referenceCode}/status")
    public PrintOrderAdminResponse updateStatus(@PathVariable String referenceCode,
                                                @Valid @RequestBody PrintStatusRequest request,
                                                HttpSession session) {
        Integer adminId = AdminGuard.requireAdmin(session);
        return orderService.updateStatus(referenceCode, request.status(), adminId);
    }
}
