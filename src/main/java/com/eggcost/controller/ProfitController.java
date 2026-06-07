package com.eggcost.controller;

import com.eggcost.dto.IndustryYearlyAvgDTO;
import com.eggcost.dto.LossWarningDTO;
import com.eggcost.dto.MonthlyProfitDTO;
import com.eggcost.service.ProfitService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/profits")
@RequiredArgsConstructor
public class ProfitController {

    private final ProfitService profitService;

    @GetMapping("/farm/{farmId}/month")
    public ResponseEntity<MonthlyProfitDTO> getMonthlyProfit(
            @PathVariable Long farmId,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM") YearMonth month) {
        return ResponseEntity.ok(profitService.calculateMonthlyProfit(farmId, month));
    }

    @GetMapping("/farm/{farmId}/curve")
    public ResponseEntity<List<MonthlyProfitDTO>> getFarmProfitCurve(
            @PathVariable Long farmId,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth startMonth,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth endMonth) {
        if (startMonth != null && endMonth != null) {
            return ResponseEntity.ok(profitService.getFarmProfitCurve(farmId, startMonth, endMonth));
        }
        return ResponseEntity.ok(profitService.getFarmProfitCurve(farmId));
    }

    @GetMapping("/industry/yearly-avg")
    public ResponseEntity<List<IndustryYearlyAvgDTO>> getIndustryYearlyAverage() {
        return ResponseEntity.ok(profitService.getIndustryYearlyAverage());
    }

    @GetMapping("/warnings")
    public ResponseEntity<List<LossWarningDTO>> getLossWarnings() {
        return ResponseEntity.ok(profitService.getLossWarnings());
    }
}
