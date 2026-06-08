package com.eggcost.controller;

import com.eggcost.dto.*;
import com.eggcost.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;

@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsService statisticsService;

    @GetMapping("/farm/{farmId}/cost-structure/month")
    public ResponseEntity<CostStructureAnalysisDTO> getCostStructureByMonth(
            @PathVariable Long farmId,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM") YearMonth month) {
        return ResponseEntity.ok(statisticsService.analyzeCostStructure(farmId, month));
    }

    @GetMapping("/farm/{farmId}/cost-structure/trend")
    public ResponseEntity<CostStructureTrendDTO> getCostStructureTrend(
            @PathVariable Long farmId,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth startMonth,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth endMonth) {
        if (startMonth != null && endMonth != null) {
            return ResponseEntity.ok(statisticsService.analyzeCostStructureTrend(farmId, startMonth, endMonth));
        }
        return ResponseEntity.ok(statisticsService.analyzeCostStructureTrend(farmId));
    }

    @GetMapping("/farm/{farmId}/benchmark/month")
    public ResponseEntity<CostBenchmarkDTO> getCostBenchmark(
            @PathVariable Long farmId,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM") YearMonth month) {
        return ResponseEntity.ok(statisticsService.benchmarkAgainstScaleTier(farmId, month));
    }

    @GetMapping("/farm/{farmId}/profit-curve/turning-point")
    public ResponseEntity<ProfitCurveWithTurningPointDTO> getProfitCurveWithTurningPoint(
            @PathVariable Long farmId,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth startMonth,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth endMonth) {
        if (startMonth != null && endMonth != null) {
            return ResponseEntity.ok(statisticsService.getProfitCurveWithTurningPoint(farmId, startMonth, endMonth));
        }
        return ResponseEntity.ok(statisticsService.getProfitCurveWithTurningPoint(farmId));
    }
}
