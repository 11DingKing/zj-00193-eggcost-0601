package com.eggcost.entity;

import com.eggcost.enums.CostStatus;
import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.YearMonth;

@Data
@Entity
@Table(name = "monthly_cost", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"farm_id", "cost_month"})
})
public class MonthlyCost {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "farm_id", nullable = false)
    private Farm farm;

    @Column(name = "cost_month", nullable = false)
    private YearMonth costMonth;

    @Column(name = "feed_cost", precision = 12, scale = 2)
    private BigDecimal feedCost = BigDecimal.ZERO;

    @Column(name = "labor_cost", precision = 12, scale = 2)
    private BigDecimal laborCost = BigDecimal.ZERO;

    @Column(name = "vaccination_cost", precision = 12, scale = 2)
    private BigDecimal vaccinationCost = BigDecimal.ZERO;

    @Column(name = "depreciation_cost", precision = 12, scale = 2)
    private BigDecimal depreciationCost = BigDecimal.ZERO;

    @Column(name = "other_cost", precision = 12, scale = 2)
    private BigDecimal otherCost = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CostStatus status = CostStatus.DRAFT;

    @Column(name = "snapshot_break_even_profit", precision = 10, scale = 4)
    private BigDecimal snapshotBreakEvenProfit;

    @Column(name = "snapshot_egg_production_jin", precision = 12, scale = 2)
    private BigDecimal snapshotEggProductionJin;

    @Column(name = "snapshot_avg_price_per_jin", precision = 10, scale = 4)
    private BigDecimal snapshotAvgPricePerJin;

    @Column(name = "snapshot_cost_per_jin", precision = 10, scale = 4)
    private BigDecimal snapshotCostPerJin;

    @Column(name = "snapshot_profit_per_jin", precision = 10, scale = 4)
    private BigDecimal snapshotProfitPerJin;

    @Column(name = "snapshot_total_profit", precision = 14, scale = 2)
    private BigDecimal snapshotTotalProfit;

    @Column(name = "snapshot_total_revenue", precision = 14, scale = 2)
    private BigDecimal snapshotTotalRevenue;

    @Column(name = "snapshot_is_loss")
    private Boolean snapshotIsLoss;
}
