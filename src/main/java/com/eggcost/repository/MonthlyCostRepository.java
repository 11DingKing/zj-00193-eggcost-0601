package com.eggcost.repository;

import com.eggcost.entity.MonthlyCost;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

@Repository
public interface MonthlyCostRepository extends JpaRepository<MonthlyCost, Long> {

    Optional<MonthlyCost> findByFarmIdAndCostMonth(Long farmId, YearMonth costMonth);

    List<MonthlyCost> findByFarmIdOrderByCostMonthAsc(Long farmId);

    @Query("SELECT mc FROM MonthlyCost mc WHERE mc.farm.id = :farmId AND mc.costMonth >= :startMonth AND mc.costMonth <= :endMonth ORDER BY mc.costMonth ASC")
    List<MonthlyCost> findByFarmIdAndCostMonthBetween(
            @Param("farmId") Long farmId,
            @Param("startMonth") YearMonth startMonth,
            @Param("endMonth") YearMonth endMonth
    );

    @Query("SELECT mc FROM MonthlyCost mc WHERE mc.costMonth >= :startMonth AND mc.costMonth <= :endMonth ORDER BY mc.farm.id, mc.costMonth ASC")
    List<MonthlyCost> findByCostMonthBetween(
            @Param("startMonth") YearMonth startMonth,
            @Param("endMonth") YearMonth endMonth
    );
}
