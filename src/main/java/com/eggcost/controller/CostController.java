package com.eggcost.controller;

import com.eggcost.dto.MonthlyCostRequest;
import com.eggcost.entity.MonthlyCost;
import com.eggcost.service.CostService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/costs")
@RequiredArgsConstructor
public class CostController {

    private final CostService costService;

    @GetMapping("/farm/{farmId}")
    public ResponseEntity<List<MonthlyCost>> getFarmCosts(@PathVariable Long farmId) {
        return ResponseEntity.ok(costService.getFarmCosts(farmId));
    }

    @GetMapping("/farm/{farmId}/month")
    public ResponseEntity<MonthlyCost> getFarmCostByMonth(
            @PathVariable Long farmId,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM") YearMonth month) {
        return costService.getFarmCostByMonth(farmId, month)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<MonthlyCost> saveOrUpdateCost(@RequestBody MonthlyCostRequest request) {
        MonthlyCost saved = costService.saveOrUpdateCost(request);
        return ResponseEntity.status(HttpStatus.OK).body(saved);
    }

    @PostMapping("/farm/{farmId}/month/{year}-{month}/confirm")
    public ResponseEntity<MonthlyCost> confirmCost(
            @PathVariable Long farmId,
            @PathVariable Integer year,
            @PathVariable Integer month) {
        YearMonth ym = YearMonth.of(year, month);
        return ResponseEntity.ok(costService.confirmCost(farmId, ym));
    }

    @PostMapping("/farm/{farmId}/month/{year}-{month}/lock")
    public ResponseEntity<MonthlyCost> lockMonthlyCost(
            @PathVariable Long farmId,
            @PathVariable Integer year,
            @PathVariable Integer month) {
        YearMonth ym = YearMonth.of(year, month);
        return ResponseEntity.ok(costService.lockMonthlyCost(farmId, ym));
    }
}
