package com.citucss.jbphoto.Controller;

import com.citucss.jbphoto.Dto.PrintMaterialResponse;
import com.citucss.jbphoto.Dto.PrintQuoteRequest;
import com.citucss.jbphoto.Dto.PrintQuoteResponse;
import com.citucss.jbphoto.Service.PrintMaterialService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/print-materials")
public class PrintMaterialController {
    private final PrintMaterialService materialService;

    public PrintMaterialController(PrintMaterialService materialService) {
        this.materialService = materialService;
    }

    @GetMapping
    public List<PrintMaterialResponse> getActiveMaterials() {
        return materialService.getActiveMaterials();
    }

    @GetMapping("/{id}")
    public PrintMaterialResponse getMaterial(@PathVariable Integer id) {
        return materialService.getActiveMaterialById(id);
    }

    @PostMapping("/quote")
    public PrintQuoteResponse quote(@Valid @RequestBody PrintQuoteRequest request) {
        return materialService.calculateQuote(request);
    }
}
