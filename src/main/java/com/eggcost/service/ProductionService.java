package com.eggcost.service;

import com.eggcost.dto.MonthlyProductionRequest;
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

import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ProductionService {

    private final MonthlyProductionRepository monthlyProductionRepository;
    private final MonthlyCostRepository monthlyCostRepository;
    private final FarmRepository farmRepository;

    public List<MonthlyProduction> getFarmProductions(Long farmId) {
        return monthlyProductionRepository.findByFarmIdOrderByProductionMonthAsc(farmId);
    }

    public Optional<MonthlyProduction> getFarmProductionByMonth(Long farmId, YearMonth month) {
        return monthlyProductionRepository.findByFarmIdAndProductionMonth(farmId, month);
    }

    @Transactional
    public MonthlyProduction saveOrUpdateProduction(MonthlyProductionRequest request) {
        YearMonth productionMonth = YearMonth.of(request.getYear(), request.getMonth());
        Farm farm = farmRepository.findById(request.getFarmId())
                .orElseThrow(() -> new EntityNotFoundException("养殖场不存在"));

        Optional<MonthlyCost> costOpt = monthlyCostRepository.findByFarmIdAndCostMonth(request.getFarmId(), productionMonth);
        if (costOpt.isPresent() && costOpt.get().getStatus() == CostStatus.MONTHLY_LOCKED) {
            throw new IllegalStateException("该月已月结锁定，无法修改产蛋量和售价");
        }

        Optional<MonthlyProduction> existingOpt = monthlyProductionRepository.findByFarmIdAndProductionMonth(request.getFarmId(), productionMonth);

        MonthlyProduction production;
        if (existingOpt.isPresent()) {
            production = existingOpt.get();
        } else {
            production = new MonthlyProduction();
            production.setFarm(farm);
            production.setProductionMonth(productionMonth);
        }

        if (request.getEggProductionJin() != null) production.setEggProductionJin(request.getEggProductionJin());
        if (request.getAvgPricePerJin() != null) production.setAvgPricePerJin(request.getAvgPricePerJin());

        return monthlyProductionRepository.save(production);
    }
}
