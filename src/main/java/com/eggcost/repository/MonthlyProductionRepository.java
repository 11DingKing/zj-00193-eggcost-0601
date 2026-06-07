package com.eggcost.repository;

import com.eggcost.entity.MonthlyProduction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

@Repository
public interface MonthlyProductionRepository extends JpaRepository<MonthlyProduction, Long> {

    Optional<MonthlyProduction> findByFarmIdAndProductionMonth(Long farmId, YearMonth productionMonth);

    List<MonthlyProduction> findByFarmIdOrderByProductionMonthAsc(Long farmId);

    @Query("SELECT mp FROM MonthlyProduction mp WHERE mp.farm.id = :farmId AND mp.productionMonth >= :startMonth AND mp.productionMonth <= :endMonth ORDER BY mp.productionMonth ASC")
    List<MonthlyProduction> findByFarmIdAndProductionMonthBetween(
            @Param("farmId") Long farmId,
            @Param("startMonth") YearMonth startMonth,
            @Param("endMonth") YearMonth endMonth
    );

    @Query("SELECT mp FROM MonthlyProduction mp WHERE mp.productionMonth >= :startMonth AND mp.productionMonth <= :endMonth ORDER BY mp.farm.id, mp.productionMonth ASC")
    List<MonthlyProduction> findByProductionMonthBetween(
            @Param("startMonth") YearMonth startMonth,
            @Param("endMonth") YearMonth endMonth
    );
}
