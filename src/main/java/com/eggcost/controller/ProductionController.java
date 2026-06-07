package com.eggcost.controller;

import com.eggcost.dto.MonthlyProductionRequest;
import com.eggcost.entity.MonthlyProduction;
import com.eggcost.service.ProductionService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/productions")
@RequiredArgsConstructor
public class ProductionController {

    private final ProductionService productionService;

    @GetMapping("/farm/{farmId}")
    public ResponseEntity<List<MonthlyProduction>> getFarmProductions(@PathVariable Long farmId) {
        return ResponseEntity.ok(productionService.getFarmProductions(farmId));
    }

    @GetMapping("/farm/{farmId}/month")
    public ResponseEntity<MonthlyProduction> getFarmProductionByMonth(
            @PathVariable Long farmId,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM") YearMonth month) {
        return productionService.getFarmProductionByMonth(farmId, month)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<MonthlyProduction> saveOrUpdateProduction(@RequestBody MonthlyProductionRequest request) {
        return ResponseEntity.ok(productionService.saveOrUpdateProduction(request));
    }
}
