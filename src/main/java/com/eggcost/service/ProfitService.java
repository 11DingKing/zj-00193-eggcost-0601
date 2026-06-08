package com.eggcost.service;

import com.eggcost.dto.IndustryYearlyAvgDTO;
import com.eggcost.dto.LossWarningDTO;
import com.eggcost.dto.MonthlyProfitDTO;
import com.eggcost.entity.Farm;
import com.eggcost.entity.MonthlyCost;
import com.eggcost.entity.MonthlyProduction;
import com.eggcost.repository.FarmRepository;
import com.eggcost.repository.MonthlyCostRepository;
import com.eggcost.repository.MonthlyProductionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProfitService {

    private final FarmRepository farmRepository;
    private final MonthlyCostRepository monthlyCostRepository;
    private final MonthlyProductionRepository monthlyProductionRepository;

    @Value("${app.warning.consecutive-loss-months:3}")
    private int consecutiveLossThreshold;

    public MonthlyProfitDTO calculateMonthlyProfit(Long farmId, YearMonth month) {
        Farm farm = farmRepository.findById(farmId).orElseThrow();
        MonthlyCost cost = monthlyCostRepository.findByFarmIdAndCostMonth(farmId, month).orElse(null);
        MonthlyProduction production = monthlyProductionRepository.findByFarmIdAndProductionMonth(farmId, month).orElse(null);

        return buildMonthlyProfitDTO(farm, cost, production, month);
    }

    public List<MonthlyProfitDTO> getFarmProfitCurve(Long farmId) {
        Farm farm = farmRepository.findById(farmId).orElseThrow();
        List<MonthlyCost> costs = monthlyCostRepository.findByFarmIdOrderByCostMonthAsc(farmId);
        List<MonthlyProduction> productions = monthlyProductionRepository.findByFarmIdOrderByProductionMonthAsc(farmId);

        Map<YearMonth, MonthlyCost> costMap = costs.stream()
                .collect(Collectors.toMap(MonthlyCost::getCostMonth, c -> c));
        Map<YearMonth, MonthlyProduction> prodMap = productions.stream()
                .collect(Collectors.toMap(MonthlyProduction::getProductionMonth, p -> p));

        Set<YearMonth> allMonths = new TreeSet<>();
        allMonths.addAll(costMap.keySet());
        allMonths.addAll(prodMap.keySet());

        if (allMonths.isEmpty()) {
            return Collections.emptyList();
        }

        YearMonth firstMonth = allMonths.iterator().next();
        YearMonth lastMonth = ((TreeSet<YearMonth>) allMonths).last();

        List<MonthlyProfitDTO> result = new ArrayList<>();
        for (YearMonth month = firstMonth; !month.isAfter(lastMonth); month = month.plusMonths(1)) {
            result.add(buildMonthlyProfitDTO(farm, costMap.get(month), prodMap.get(month), month));
        }
        return result;
    }

    public List<MonthlyProfitDTO> getFarmProfitCurve(Long farmId, YearMonth startMonth, YearMonth endMonth) {
        Farm farm = farmRepository.findById(farmId).orElseThrow();
        List<MonthlyCost> costs = monthlyCostRepository.findByFarmIdAndCostMonthBetween(farmId, startMonth, endMonth);
        List<MonthlyProduction> productions = monthlyProductionRepository.findByFarmIdAndProductionMonthBetween(farmId, startMonth, endMonth);

        Map<YearMonth, MonthlyCost> costMap = costs.stream()
                .collect(Collectors.toMap(MonthlyCost::getCostMonth, c -> c));
        Map<YearMonth, MonthlyProduction> prodMap = productions.stream()
                .collect(Collectors.toMap(MonthlyProduction::getProductionMonth, p -> p));

        List<MonthlyProfitDTO> result = new ArrayList<>();
        for (YearMonth month = startMonth; !month.isAfter(endMonth); month = month.plusMonths(1)) {
            result.add(buildMonthlyProfitDTO(farm, costMap.get(month), prodMap.get(month), month));
        }
        return result;
    }

    public List<IndustryYearlyAvgDTO> getIndustryYearlyAverage() {
        List<Farm> allFarms = farmRepository.findAll();
        if (allFarms.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Integer, List<MonthlyProfitDTO>> yearProfitsMap = new HashMap<>();

        for (Farm farm : allFarms) {
            List<MonthlyProfitDTO> profits = getFarmProfitCurve(farm.getId());
            for (MonthlyProfitDTO dto : profits) {
                if (dto.getCostPerJin() != null && dto.getProfitPerJin() != null && dto.getAvgPricePerJin() != null) {
                    int year = dto.getMonth().getYear();
                    yearProfitsMap.computeIfAbsent(year, k -> new ArrayList<>()).add(dto);
                }
            }
        }

        List<IndustryYearlyAvgDTO> result = new ArrayList<>();
        for (Map.Entry<Integer, List<MonthlyProfitDTO>> entry : yearProfitsMap.entrySet()) {
            List<MonthlyProfitDTO> dtos = entry.getValue();
            Set<Long> farmIds = dtos.stream().map(MonthlyProfitDTO::getFarmId).collect(Collectors.toSet());

            BigDecimal totalProduction = BigDecimal.ZERO;
            BigDecimal totalProfitAmount = BigDecimal.ZERO;
            BigDecimal totalCostAmount = BigDecimal.ZERO;
            BigDecimal totalRevenueAmount = BigDecimal.ZERO;

            for (MonthlyProfitDTO dto : dtos) {
                if (dto.getEggProductionJin() != null && dto.getEggProductionJin().compareTo(BigDecimal.ZERO) > 0) {
                    BigDecimal production = dto.getEggProductionJin();
                    totalProduction = totalProduction.add(production);
                    if (dto.getProfitPerJin() != null) {
                        totalProfitAmount = totalProfitAmount.add(dto.getProfitPerJin().multiply(production));
                    }
                    if (dto.getCostPerJin() != null) {
                        totalCostAmount = totalCostAmount.add(dto.getCostPerJin().multiply(production));
                    }
                    if (dto.getAvgPricePerJin() != null) {
                        totalRevenueAmount = totalRevenueAmount.add(dto.getAvgPricePerJin().multiply(production));
                    }
                }
            }

            if (totalProduction.compareTo(BigDecimal.ZERO) > 0) {
                result.add(IndustryYearlyAvgDTO.builder()
                        .year(entry.getKey())
                        .avgProfitPerJin(totalProfitAmount.divide(totalProduction, 4, RoundingMode.HALF_UP))
                        .avgCostPerJin(totalCostAmount.divide(totalProduction, 4, RoundingMode.HALF_UP))
                        .avgPricePerJin(totalRevenueAmount.divide(totalProduction, 4, RoundingMode.HALF_UP))
                        .farmCount(farmIds.size())
                        .build());
            }
        }

        result.sort(Comparator.comparing(IndustryYearlyAvgDTO::getYear));
        return result;
    }

    public List<LossWarningDTO> getLossWarnings() {
        List<Farm> allFarms = farmRepository.findAll();
        List<LossWarningDTO> warnings = new ArrayList<>();

        for (Farm farm : allFarms) {
            List<MonthlyProfitDTO> profits = getFarmProfitCurve(farm.getId());
            if (profits.isEmpty()) continue;

            List<String> lossMonths = new ArrayList<>();
            int consecutiveCount = 0;
            int maxConsecutive = 0;
            boolean prevLoss = false;

            for (MonthlyProfitDTO dto : profits) {
                Boolean isLoss = dto.getIsLoss();
                if (isLoss != null) {
                    if (isLoss) {
                        consecutiveCount++;
                        lossMonths.add(dto.getMonth().toString());
                        maxConsecutive = Math.max(maxConsecutive, consecutiveCount);
                        prevLoss = true;
                    } else {
                        consecutiveCount = 0;
                        lossMonths.clear();
                        prevLoss = false;
                    }
                } else {
                    if (prevLoss) {
                        consecutiveCount++;
                        lossMonths.add(dto.getMonth().toString());
                        maxConsecutive = Math.max(maxConsecutive, consecutiveCount);
                    }
                }
            }

            int currentConsecutive = 0;
            List<String> currentLossMonths = new ArrayList<>();
            boolean trailingLoss = false;
            for (int i = profits.size() - 1; i >= 0; i--) {
                MonthlyProfitDTO dto = profits.get(i);
                Boolean isLoss = dto.getIsLoss();
                if (isLoss != null) {
                    if (isLoss) {
                        currentConsecutive++;
                        currentLossMonths.add(0, dto.getMonth().toString());
                        trailingLoss = true;
                    } else {
                        break;
                    }
                } else {
                    if (trailingLoss || currentConsecutive > 0) {
                        currentConsecutive++;
                        currentLossMonths.add(0, dto.getMonth().toString());
                    } else {
                        break;
                    }
                }
            }

            if (currentConsecutive >= consecutiveLossThreshold) {
                warnings.add(LossWarningDTO.builder()
                        .farmId(farm.getId())
                        .farmName(farm.getName())
                        .consecutiveLossMonths(currentConsecutive)
                        .lossMonths(currentLossMonths)
                        .suggestion("已连续" + currentConsecutive + "个月亏损，建议缩减养殖规模，优化成本结构。")
                        .build());
            }
        }

        warnings.sort(Comparator.comparing(LossWarningDTO::getConsecutiveLossMonths).reversed());
        return warnings;
    }

    private MonthlyProfitDTO buildMonthlyProfitDTO(Farm farm, MonthlyCost cost, MonthlyProduction production, YearMonth month) {
        boolean isLocked = cost != null && cost.getStatus() == com.eggcost.enums.CostStatus.MONTHLY_LOCKED;

        BigDecimal feedCost = cost != null ? cost.getFeedCost() : BigDecimal.ZERO;
        BigDecimal laborCost = cost != null ? cost.getLaborCost() : BigDecimal.ZERO;
        BigDecimal vaccinationCost = cost != null ? cost.getVaccinationCost() : BigDecimal.ZERO;
        BigDecimal depreciationCost = cost != null ? cost.getDepreciationCost() : BigDecimal.ZERO;
        BigDecimal otherCost = cost != null ? cost.getOtherCost() : BigDecimal.ZERO;
        BigDecimal totalCost = feedCost.add(laborCost).add(vaccinationCost).add(depreciationCost).add(otherCost);

        BigDecimal eggProduction;
        BigDecimal avgPrice;
        BigDecimal totalRevenue;
        BigDecimal breakEvenProfit;
        BigDecimal costPerJin;
        BigDecimal profitPerJin;
        BigDecimal totalProfit;
        Boolean isLoss;

        if (isLocked) {
            eggProduction = cost.getSnapshotEggProductionJin() != null ? cost.getSnapshotEggProductionJin() : BigDecimal.ZERO;
            avgPrice = cost.getSnapshotAvgPricePerJin() != null ? cost.getSnapshotAvgPricePerJin() : BigDecimal.ZERO;
            totalRevenue = cost.getSnapshotTotalRevenue() != null ? cost.getSnapshotTotalRevenue() : BigDecimal.ZERO;
            breakEvenProfit = cost.getSnapshotBreakEvenProfit() != null ? cost.getSnapshotBreakEvenProfit() : BigDecimal.ZERO;
            costPerJin = cost.getSnapshotCostPerJin();
            profitPerJin = cost.getSnapshotProfitPerJin();
            totalProfit = cost.getSnapshotTotalProfit();
            isLoss = cost.getSnapshotIsLoss();
        } else {
            eggProduction = production != null ? production.getEggProductionJin() : BigDecimal.ZERO;
            avgPrice = production != null ? production.getAvgPricePerJin() : BigDecimal.ZERO;
            totalRevenue = eggProduction.multiply(avgPrice);
            breakEvenProfit = farm.getBreakEvenProfit() != null ? farm.getBreakEvenProfit() : BigDecimal.ZERO;

            costPerJin = null;
            profitPerJin = null;
            totalProfit = null;
            isLoss = null;

            if (eggProduction.compareTo(BigDecimal.ZERO) > 0) {
                costPerJin = totalCost.divide(eggProduction, 4, RoundingMode.HALF_UP);
                profitPerJin = avgPrice.subtract(costPerJin);
                totalProfit = totalRevenue.subtract(totalCost);
                isLoss = profitPerJin.compareTo(breakEvenProfit) < 0;
            }
        }

        BigDecimal feedProp = BigDecimal.ZERO;
        BigDecimal laborProp = BigDecimal.ZERO;
        BigDecimal vaccinationProp = BigDecimal.ZERO;
        BigDecimal depreciationProp = BigDecimal.ZERO;
        BigDecimal otherProp = BigDecimal.ZERO;
        if (totalCost.compareTo(BigDecimal.ZERO) > 0) {
            feedProp = feedCost.divide(totalCost, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100));
            laborProp = laborCost.divide(totalCost, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100));
            vaccinationProp = vaccinationCost.divide(totalCost, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100));
            depreciationProp = depreciationCost.divide(totalCost, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100));
            otherProp = otherCost.divide(totalCost, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100));
        }

        return MonthlyProfitDTO.builder()
                .farmId(farm.getId())
                .farmName(farm.getName())
                .month(month)
                .feedCost(feedCost)
                .laborCost(laborCost)
                .vaccinationCost(vaccinationCost)
                .depreciationCost(depreciationCost)
                .otherCost(otherCost)
                .totalCost(totalCost)
                .eggProductionJin(eggProduction)
                .avgPricePerJin(avgPrice)
                .totalRevenue(totalRevenue)
                .costPerJin(costPerJin)
                .profitPerJin(profitPerJin)
                .totalProfit(totalProfit)
                .costStatus(cost != null ? cost.getStatus().name() : null)
                .isLoss(isLoss)
                .feedCostProportion(feedProp)
                .laborCostProportion(laborProp)
                .vaccinationCostProportion(vaccinationProp)
                .depreciationCostProportion(depreciationProp)
                .otherCostProportion(otherProp)
                .isTurningPoint(false)
                .build();
    }
}
