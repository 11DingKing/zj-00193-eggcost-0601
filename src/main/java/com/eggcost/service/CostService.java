package com.eggcost.service;

import com.eggcost.dto.MonthlyCostRequest;
import com.eggcost.entity.Farm;
import com.eggcost.entity.MonthlyCost;
import com.eggcost.entity.MonthlyProduction;
import com.eggcost.enums.CostStatus;
import com.eggcost.repository.FarmRepository;
import com.eggcost.repository.MonthlyCostRepository;
import com.eggcost.repository.MonthlyProductionRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CostService {

    private final MonthlyCostRepository monthlyCostRepository;
    private final MonthlyProductionRepository monthlyProductionRepository;
    private final FarmRepository farmRepository;

    public List<MonthlyCost> getFarmCosts(Long farmId) {
        return monthlyCostRepository.findByFarmIdOrderByCostMonthAsc(farmId);
    }

    public Optional<MonthlyCost> getFarmCostByMonth(Long farmId, YearMonth month) {
        return monthlyCostRepository.findByFarmIdAndCostMonth(farmId, month);
    }

    @Transactional
    public MonthlyCost saveOrUpdateCost(MonthlyCostRequest request) {
        YearMonth costMonth = YearMonth.of(request.getYear(), request.getMonth());
        Farm farm = farmRepository.findById(request.getFarmId())
                .orElseThrow(() -> new EntityNotFoundException("养殖场不存在"));

        Optional<MonthlyCost> existingOpt = monthlyCostRepository.findByFarmIdAndCostMonth(request.getFarmId(), costMonth);

        MonthlyCost cost;
        if (existingOpt.isPresent()) {
            cost = existingOpt.get();
            if (cost.getStatus() == CostStatus.MONTHLY_LOCKED) {
                throw new IllegalStateException("该月已月结锁定，无法修改");
            }
        } else {
            cost = new MonthlyCost();
            cost.setFarm(farm);
            cost.setCostMonth(costMonth);
        }

        if (request.getFeedCost() != null) cost.setFeedCost(request.getFeedCost());
        if (request.getLaborCost() != null) cost.setLaborCost(request.getLaborCost());
        if (request.getVaccinationCost() != null) cost.setVaccinationCost(request.getVaccinationCost());
        if (request.getDepreciationCost() != null) cost.setDepreciationCost(request.getDepreciationCost());
        if (request.getOtherCost() != null) cost.setOtherCost(request.getOtherCost());
        if (request.getStatus() != null) cost.setStatus(request.getStatus());

        return monthlyCostRepository.save(cost);
    }

    @Transactional
    public MonthlyCost confirmCost(Long farmId, YearMonth month) {
        MonthlyCost cost = monthlyCostRepository.findByFarmIdAndCostMonth(farmId, month)
                .orElseThrow(() -> new EntityNotFoundException("该月成本记录不存在"));
        if (cost.getStatus() == CostStatus.MONTHLY_LOCKED) {
            throw new IllegalStateException("该月已月结锁定，无法修改");
        }
        cost.setStatus(CostStatus.CONFIRMED);
        return monthlyCostRepository.save(cost);
    }

    @Transactional
    public MonthlyCost lockMonthlyCost(Long farmId, YearMonth month) {
        MonthlyCost cost = monthlyCostRepository.findByFarmIdAndCostMonth(farmId, month)
                .orElseThrow(() -> new EntityNotFoundException("该月成本记录不存在"));
        if (cost.getStatus() == CostStatus.MONTHLY_LOCKED) {
            return cost;
        }

        MonthlyProduction production = monthlyProductionRepository
                .findByFarmIdAndProductionMonth(farmId, month).orElse(null);
        Farm farm = farmRepository.findById(farmId).orElseThrow();

        BigDecimal feedCost = cost.getFeedCost();
        BigDecimal laborCost = cost.getLaborCost();
        BigDecimal vaccinationCost = cost.getVaccinationCost();
        BigDecimal depreciationCost = cost.getDepreciationCost();
        BigDecimal otherCost = cost.getOtherCost();
        BigDecimal totalCost = feedCost.add(laborCost).add(vaccinationCost).add(depreciationCost).add(otherCost);

        BigDecimal eggProduction = production != null ? production.getEggProductionJin() : BigDecimal.ZERO;
        BigDecimal avgPrice = production != null ? production.getAvgPricePerJin() : BigDecimal.ZERO;
        BigDecimal totalRevenue = eggProduction.multiply(avgPrice);

        BigDecimal breakEvenProfit = farm.getBreakEvenProfit() != null ? farm.getBreakEvenProfit() : BigDecimal.ZERO;

        BigDecimal costPerJin = null;
        BigDecimal profitPerJin = null;
        BigDecimal totalProfit = null;
        Boolean isLoss = null;

        if (eggProduction.compareTo(BigDecimal.ZERO) > 0) {
            costPerJin = totalCost.divide(eggProduction, 4, RoundingMode.HALF_UP);
            profitPerJin = avgPrice.subtract(costPerJin);
            totalProfit = totalRevenue.subtract(totalCost);
            isLoss = profitPerJin.compareTo(breakEvenProfit) < 0;
        }

        cost.setSnapshotBreakEvenProfit(breakEvenProfit);
        cost.setSnapshotEggProductionJin(eggProduction);
        cost.setSnapshotAvgPricePerJin(avgPrice);
        cost.setSnapshotCostPerJin(costPerJin);
        cost.setSnapshotProfitPerJin(profitPerJin);
        cost.setSnapshotTotalProfit(totalProfit);
        cost.setSnapshotTotalRevenue(totalRevenue);
        cost.setSnapshotIsLoss(isLoss);

        cost.setStatus(CostStatus.MONTHLY_LOCKED);
        return monthlyCostRepository.save(cost);
    }

    public MonthlyProduction saveOrUpdateProduction(MonthlyCostRequest request) {
        return null;
    }

    public BigDecimal getTotalCost(MonthlyCost cost) {
        return cost.getFeedCost()
                .add(cost.getLaborCost())
                .add(cost.getVaccinationCost())
                .add(cost.getDepreciationCost())
                .add(cost.getOtherCost());
    }
}
