package com.eggcost.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.YearMonth;

@Data
@Entity
@Table(name = "monthly_production", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"farm_id", "production_month"})
})
public class MonthlyProduction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "farm_id", nullable = false)
    private Farm farm;

    @Column(name = "production_month", nullable = false)
    private YearMonth productionMonth;

    @Column(name = "egg_production_jin", precision = 12, scale = 2)
    private BigDecimal eggProductionJin = BigDecimal.ZERO;

    @Column(name = "avg_price_per_jin", precision = 10, scale = 4)
    private BigDecimal avgPricePerJin = BigDecimal.ZERO;
}
