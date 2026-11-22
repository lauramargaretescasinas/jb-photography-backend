package com.citucss.jbphoto.Controller;

import com.citucss.jbphoto.Dto.PrintMaterialRequest;
import com.citucss.jbphoto.Dto.PrintMaterialResponse;
import com.citucss.jbphoto.Service.PrintMaterialService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/print-materials")
public class AdminPrintMaterialController {
    private final PrintMaterialService materialService;

    public AdminPrintMaterialController(PrintMaterialService materialService) {
        this.materialService = materialService;
    }

    @GetMapping
    public List<PrintMaterialResponse> getAll(HttpSession session) {
        AdminGuard.requireAdmin(session);
        return materialService.getAllForAdmin();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PrintMaterialResponse create(@Valid @RequestBody PrintMaterialRequest request, HttpSession session) {
        AdminGuard.requireAdmin(session);
        return materialService.create(request);
    }

    @PutMapping("/{id}")
    public PrintMaterialResponse update(@PathVariable Integer id,
                                        @Valid @RequestBody PrintMaterialRequest request,
                                        HttpSession session) {
        AdminGuard.requireAdmin(session);
        return materialService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public Map<String, String> delete(@PathVariable Integer id, HttpSession session) {
        AdminGuard.requireAdmin(session);
        return materialService.deleteOrDeactivate(id);
    }
}
