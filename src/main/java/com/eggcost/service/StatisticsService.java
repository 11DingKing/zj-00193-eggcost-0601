package com.eggcost.service;

import com.eggcost.dto.*;
import com.eggcost.entity.Farm;
import com.eggcost.entity.MonthlyCost;
import com.eggcost.entity.MonthlyProduction;
import com.eggcost.enums.FarmScaleTier;
import com.eggcost.repository.FarmRepository;
import com.eggcost.repository.MonthlyCostRepository;
import com.eggcost.repository.MonthlyProductionRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StatisticsService {

    private final FarmRepository farmRepository;
    private final MonthlyCostRepository monthlyCostRepository;
    private final MonthlyProductionRepository monthlyProductionRepository;
    private final ProfitService profitService;

    private static final String COST_TYPE_FEED = "feed";
    private static final String COST_TYPE_LABOR = "labor";
    private static final String COST_TYPE_VACCINATION = "vaccination";
    private static final String COST_TYPE_DEPRECIATION = "depreciation";
    private static final String COST_TYPE_OTHER = "other";

    private static final Map<String, String> COST_TYPE_NAMES = Map.of(
            COST_TYPE_FEED, "饲料成本",
            COST_TYPE_LABOR, "人工成本",
            COST_TYPE_VACCINATION, "防疫成本",
            COST_TYPE_DEPRECIATION, "折旧成本",
            COST_TYPE_OTHER, "其他成本"
    );

    private static final Map<String, String> COST_TYPE_SUGGESTIONS = Map.of(
            COST_TYPE_FEED, "建议优化饲料配方，降低采购成本，减少浪费",
            COST_TYPE_LABOR, "建议优化人员配置，提高劳动效率",
            COST_TYPE_VACCINATION, "建议评估防疫方案，合理使用疫苗",
            COST_TYPE_DEPRECIATION, "建议评估设备利用率，优化资产配置",
            COST_TYPE_OTHER, "建议梳理其他费用明细，控制非生产性支出"
    );

    public CostStructureAnalysisDTO analyzeCostStructure(Long farmId, YearMonth month) {
        Farm farm = farmRepository.findById(farmId)
                .orElseThrow(() -> new EntityNotFoundException("养殖场不存在"));
        MonthlyCost cost = monthlyCostRepository.findByFarmIdAndCostMonth(farmId, month).orElse(null);
        MonthlyProduction production = monthlyProductionRepository.findByFarmIdAndProductionMonth(farmId, month).orElse(null);

        return buildCostStructureAnalysis(farm, cost, production, month);
    }

    public CostStructureTrendDTO analyzeCostStructureTrend(Long farmId) {
        Farm farm = farmRepository.findById(farmId)
                .orElseThrow(() -> new EntityNotFoundException("养殖场不存在"));
        List<MonthlyCost> costs = monthlyCostRepository.findByFarmIdOrderByCostMonthAsc(farmId);
        List<MonthlyProduction> productions = monthlyProductionRepository.findByFarmIdOrderByProductionMonthAsc(farmId);

        Map<YearMonth, MonthlyCost> costMap = costs.stream()
                .collect(Collectors.toMap(MonthlyCost::getCostMonth, c -> c));
        Map<YearMonth, MonthlyProduction> prodMap = productions.stream()
                .collect(Collectors.toMap(MonthlyProduction::getProductionMonth, p -> p));

        Set<YearMonth> allMonths = new TreeSet<>();
        allMonths.addAll(costMap.keySet());
        allMonths.addAll(prodMap.keySet());

        List<CostStructureAnalysisDTO> monthlyData = new ArrayList<>();
        for (YearMonth month : allMonths) {
            monthlyData.add(buildCostStructureAnalysis(farm, costMap.get(month), prodMap.get(month), month));
        }

        return CostStructureTrendDTO.builder()
                .farmId(farm.getId())
                .farmName(farm.getName())
                .monthlyData(monthlyData)
                .build();
    }

    public CostStructureTrendDTO analyzeCostStructureTrend(Long farmId, YearMonth startMonth, YearMonth endMonth) {
        Farm farm = farmRepository.findById(farmId)
                .orElseThrow(() -> new EntityNotFoundException("养殖场不存在"));
        List<MonthlyCost> costs = monthlyCostRepository.findByFarmIdAndCostMonthBetween(farmId, startMonth, endMonth);
        List<MonthlyProduction> productions = monthlyProductionRepository.findByFarmIdAndProductionMonthBetween(farmId, startMonth, endMonth);

        Map<YearMonth, MonthlyCost> costMap = costs.stream()
                .collect(Collectors.toMap(MonthlyCost::getCostMonth, c -> c));
        Map<YearMonth, MonthlyProduction> prodMap = productions.stream()
                .collect(Collectors.toMap(MonthlyProduction::getProductionMonth, p -> p));

        Set<YearMonth> allMonths = new TreeSet<>();
        allMonths.addAll(costMap.keySet());
        allMonths.addAll(prodMap.keySet());

        List<CostStructureAnalysisDTO> monthlyData = new ArrayList<>();
        for (YearMonth month : allMonths) {
            if (!month.isBefore(startMonth) && !month.isAfter(endMonth)) {
                monthlyData.add(buildCostStructureAnalysis(farm, costMap.get(month), prodMap.get(month), month));
            }
        }

        return CostStructureTrendDTO.builder()
                .farmId(farm.getId())
                .farmName(farm.getName())
                .monthlyData(monthlyData)
                .build();
    }

    public CostBenchmarkDTO benchmarkAgainstScaleTier(Long farmId, YearMonth month) {
        Farm farm = farmRepository.findById(farmId)
                .orElseThrow(() -> new EntityNotFoundException("养殖场不存在"));
        FarmScaleTier tier = FarmScaleTier.fromChickenCount(farm.getChickenCount());

        List<Farm> peerFarms = farmRepository.findByChickenCountBetweenExcludeId(
                tier.getMinChickens(), tier.getMaxChickens(), farmId);

        MonthlyCost farmCost = monthlyCostRepository.findByFarmIdAndCostMonth(farmId, month).orElse(null);
        MonthlyProduction farmProd = monthlyProductionRepository.findByFarmIdAndProductionMonth(farmId, month).orElse(null);

        BigDecimal farmFeed = farmCost != null ? farmCost.getFeedCost() : BigDecimal.ZERO;
        BigDecimal farmLabor = farmCost != null ? farmCost.getLaborCost() : BigDecimal.ZERO;
        BigDecimal farmVaccination = farmCost != null ? farmCost.getVaccinationCost() : BigDecimal.ZERO;
        BigDecimal farmDepreciation = farmCost != null ? farmCost.getDepreciationCost() : BigDecimal.ZERO;
        BigDecimal farmOther = farmCost != null ? farmCost.getOtherCost() : BigDecimal.ZERO;
        BigDecimal farmTotal = farmFeed.add(farmLabor).add(farmVaccination).add(farmDepreciation).add(farmOther);
        BigDecimal farmEggs = farmProd != null ? farmProd.getEggProductionJin() : BigDecimal.ZERO;

        Map<String, BigDecimal> peerTotalByType = new HashMap<>();
        peerTotalByType.put(COST_TYPE_FEED, BigDecimal.ZERO);
        peerTotalByType.put(COST_TYPE_LABOR, BigDecimal.ZERO);
        peerTotalByType.put(COST_TYPE_VACCINATION, BigDecimal.ZERO);
        peerTotalByType.put(COST_TYPE_DEPRECIATION, BigDecimal.ZERO);
        peerTotalByType.put(COST_TYPE_OTHER, BigDecimal.ZERO);

        BigDecimal peerTotalCost = BigDecimal.ZERO;
        BigDecimal peerTotalEggs = BigDecimal.ZERO;
        int validPeerCount = 0;

        for (Farm peer : peerFarms) {
            Optional<MonthlyCost> peerCostOpt = monthlyCostRepository.findByFarmIdAndCostMonth(peer.getId(), month);
            Optional<MonthlyProduction> peerProdOpt = monthlyProductionRepository.findByFarmIdAndProductionMonth(peer.getId(), month);
            if (peerCostOpt.isPresent() && peerProdOpt.isPresent()) {
                MonthlyCost pc = peerCostOpt.get();
                MonthlyProduction pp = peerProdOpt.get();
                peerTotalByType.merge(COST_TYPE_FEED, pc.getFeedCost(), BigDecimal::add);
                peerTotalByType.merge(COST_TYPE_LABOR, pc.getLaborCost(), BigDecimal::add);
                peerTotalByType.merge(COST_TYPE_VACCINATION, pc.getVaccinationCost(), BigDecimal::add);
                peerTotalByType.merge(COST_TYPE_DEPRECIATION, pc.getDepreciationCost(), BigDecimal::add);
                peerTotalByType.merge(COST_TYPE_OTHER, pc.getOtherCost(), BigDecimal::add);
                peerTotalCost = peerTotalCost.add(pc.getFeedCost().add(pc.getLaborCost())
                        .add(pc.getVaccinationCost()).add(pc.getDepreciationCost()).add(pc.getOtherCost()));
                peerTotalEggs = peerTotalEggs.add(pp.getEggProductionJin());
                validPeerCount++;
            }
        }

        int divisor = Math.max(validPeerCount, 1);

        Map<String, BigDecimal> farmAmountByType = Map.of(
                COST_TYPE_FEED, farmFeed,
                COST_TYPE_LABOR, farmLabor,
                COST_TYPE_VACCINATION, farmVaccination,
                COST_TYPE_DEPRECIATION, farmDepreciation,
                COST_TYPE_OTHER, farmOther
        );

        List<CostBenchmarkItemDTO> items = new ArrayList<>();
        for (String type : Arrays.asList(COST_TYPE_FEED, COST_TYPE_LABOR, COST_TYPE_VACCINATION, COST_TYPE_DEPRECIATION, COST_TYPE_OTHER)) {
            BigDecimal farmAmount = farmAmountByType.get(type);
            BigDecimal avgAmount = peerTotalByType.get(type).divide(BigDecimal.valueOf(divisor), 2, RoundingMode.HALF_UP);
            BigDecimal farmProp = farmTotal.compareTo(BigDecimal.ZERO) > 0
                    ? farmAmount.divide(farmTotal, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100))
                    : BigDecimal.ZERO;
            BigDecimal avgProp = peerTotalCost.compareTo(BigDecimal.ZERO) > 0
                    ? peerTotalByType.get(type).divide(peerTotalCost, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100))
                    : BigDecimal.ZERO;
            boolean higher = farmAmount.compareTo(avgAmount) > 0;

            items.add(CostBenchmarkItemDTO.builder()
                    .costType(type)
                    .costTypeName(COST_TYPE_NAMES.get(type))
                    .farmAmount(farmAmount)
                    .farmProportion(farmProp)
                    .avgAmount(avgAmount)
                    .avgProportion(avgProp)
                    .amountDiff(farmAmount.subtract(avgAmount))
                    .proportionDiff(farmProp.subtract(avgProp))
                    .higherThanAvg(higher)
                    .suggestion(higher ? COST_TYPE_SUGGESTIONS.get(type) : "该项成本控制良好")
                    .build());
        }

        BigDecimal farmCostPerJin = farmEggs.compareTo(BigDecimal.ZERO) > 0
                ? farmTotal.divide(farmEggs, 4, RoundingMode.HALF_UP)
                : null;
        BigDecimal avgCostPerJin = peerTotalEggs.compareTo(BigDecimal.ZERO) > 0
                ? peerTotalCost.divide(peerTotalEggs, 4, RoundingMode.HALF_UP)
                : null;

        return CostBenchmarkDTO.builder()
                .farmId(farm.getId())
                .farmName(farm.getName())
                .scaleTier(tier.name())
                .scaleTierDescription(tier.getDescription())
                .peerFarmCount(validPeerCount)
                .month(month)
                .farmTotalCost(farmTotal)
                .avgTotalCost(peerTotalCost.divide(BigDecimal.valueOf(divisor), 2, RoundingMode.HALF_UP))
                .farmCostPerJin(farmCostPerJin)
                .avgCostPerJin(avgCostPerJin)
                .items(items)
                .build();
    }

    public ProfitCurveWithTurningPointDTO getProfitCurveWithTurningPoint(Long farmId) {
        List<MonthlyProfitDTO> curve = profitService.getFarmProfitCurve(farmId);
        return buildCurveWithTurningPoint(farmId, curve);
    }

    public ProfitCurveWithTurningPointDTO getProfitCurveWithTurningPoint(Long farmId, YearMonth startMonth, YearMonth endMonth) {
        List<MonthlyProfitDTO> curve = profitService.getFarmProfitCurve(farmId, startMonth, endMonth);
        return buildCurveWithTurningPoint(farmId, curve);
    }

    private ProfitCurveWithTurningPointDTO buildCurveWithTurningPoint(Long farmId, List<MonthlyProfitDTO> curve) {
        Farm farm = farmRepository.findById(farmId).orElseThrow();
        YearMonth turningPoint = findTurningPoint(curve);

        for (MonthlyProfitDTO dto : curve) {
            if (turningPoint != null && dto.getMonth().equals(turningPoint)) {
                dto.setIsTurningPoint(true);
            } else if (dto.getIsTurningPoint() == null) {
                dto.setIsTurningPoint(false);
            }
            enrichCostProportions(dto);
        }

        return ProfitCurveWithTurningPointDTO.builder()
                .farmId(farm.getId())
                .farmName(farm.getName())
                .turningPointMonth(turningPoint)
                .hasTurningPoint(turningPoint != null)
                .profitCurve(curve)
                .build();
    }

    private YearMonth findTurningPoint(List<MonthlyProfitDTO> curve) {
        for (int i = 1; i < curve.size(); i++) {
            MonthlyProfitDTO prev = curve.get(i - 1);
            MonthlyProfitDTO curr = curve.get(i);
            if (prev.getIsLoss() != null && curr.getIsLoss() != null
                    && prev.getIsLoss() && !curr.getIsLoss()) {
                return curr.getMonth();
            }
        }
        return null;
    }

    private void enrichCostProportions(MonthlyProfitDTO dto) {
        BigDecimal total = dto.getTotalCost();
        if (total == null || total.compareTo(BigDecimal.ZERO) <= 0) {
            dto.setFeedCostProportion(BigDecimal.ZERO);
            dto.setLaborCostProportion(BigDecimal.ZERO);
            dto.setVaccinationCostProportion(BigDecimal.ZERO);
            dto.setDepreciationCostProportion(BigDecimal.ZERO);
            dto.setOtherCostProportion(BigDecimal.ZERO);
            return;
        }
        dto.setFeedCostProportion(calcProp(dto.getFeedCost(), total));
        dto.setLaborCostProportion(calcProp(dto.getLaborCost(), total));
        dto.setVaccinationCostProportion(calcProp(dto.getVaccinationCost(), total));
        dto.setDepreciationCostProportion(calcProp(dto.getDepreciationCost(), total));
        dto.setOtherCostProportion(calcProp(dto.getOtherCost(), total));
    }

    private BigDecimal calcProp(BigDecimal amount, BigDecimal total) {
        if (amount == null) return BigDecimal.ZERO;
        return amount.divide(total, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100));
    }

    private CostStructureAnalysisDTO buildCostStructureAnalysis(Farm farm, MonthlyCost cost, MonthlyProduction production, YearMonth month) {
        BigDecimal feedCost = cost != null ? cost.getFeedCost() : BigDecimal.ZERO;
        BigDecimal laborCost = cost != null ? cost.getLaborCost() : BigDecimal.ZERO;
        BigDecimal vaccinationCost = cost != null ? cost.getVaccinationCost() : BigDecimal.ZERO;
        BigDecimal depreciationCost = cost != null ? cost.getDepreciationCost() : BigDecimal.ZERO;
        BigDecimal otherCost = cost != null ? cost.getOtherCost() : BigDecimal.ZERO;
        BigDecimal totalCost = feedCost.add(laborCost).add(vaccinationCost).add(depreciationCost).add(otherCost);
        BigDecimal eggProduction = production != null ? production.getEggProductionJin() : BigDecimal.ZERO;

        BigDecimal costPerJin = eggProduction.compareTo(BigDecimal.ZERO) > 0
                ? totalCost.divide(eggProduction, 4, RoundingMode.HALF_UP)
                : null;

        List<CostStructureItemDTO> items = Arrays.asList(
                buildItem(COST_TYPE_FEED, feedCost, totalCost, eggProduction),
                buildItem(COST_TYPE_LABOR, laborCost, totalCost, eggProduction),
                buildItem(COST_TYPE_VACCINATION, vaccinationCost, totalCost, eggProduction),
                buildItem(COST_TYPE_DEPRECIATION, depreciationCost, totalCost, eggProduction),
                buildItem(COST_TYPE_OTHER, otherCost, totalCost, eggProduction)
        );

        return CostStructureAnalysisDTO.builder()
                .farmId(farm.getId())
                .farmName(farm.getName())
                .month(month)
                .totalCost(totalCost)
                .eggProductionJin(eggProduction)
                .totalCostPerJin(costPerJin)
                .items(items)
                .build();
    }

    private CostStructureItemDTO buildItem(String type, BigDecimal amount, BigDecimal totalCost, BigDecimal eggProduction) {
        BigDecimal proportion = totalCost.compareTo(BigDecimal.ZERO) > 0
                ? amount.divide(totalCost, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100))
                : BigDecimal.ZERO;
        BigDecimal costPerJin = eggProduction.compareTo(BigDecimal.ZERO) > 0
                ? amount.divide(eggProduction, 4, RoundingMode.HALF_UP)
                : null;
        return CostStructureItemDTO.builder()
                .costType(type)
                .costTypeName(COST_TYPE_NAMES.get(type))
                .amount(amount)
                .proportion(proportion)
                .costPerJin(costPerJin)
                .build();
    }
}
