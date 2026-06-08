package com.eggcost.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.YearMonth;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MonthlyProfitDTO {

    private Long farmId;
    private String farmName;
    private YearMonth month;
    private BigDecimal feedCost;
    private BigDecimal laborCost;
    private BigDecimal vaccinationCost;
    private BigDecimal depreciationCost;
    private BigDecimal otherCost;
    private BigDecimal totalCost;
    private BigDecimal eggProductionJin;
    private BigDecimal avgPricePerJin;
    private BigDecimal totalRevenue;
    private BigDecimal costPerJin;
    private BigDecimal profitPerJin;
    private BigDecimal totalProfit;
    private String costStatus;
    private Boolean isLoss;
    private BigDecimal feedCostProportion;
    private BigDecimal laborCostProportion;
    private BigDecimal vaccinationCostProportion;
    private BigDecimal depreciationCostProportion;
    private BigDecimal otherCostProportion;
    private Boolean isTurningPoint;
}
