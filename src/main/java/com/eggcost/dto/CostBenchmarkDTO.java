package com.eggcost.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CostBenchmarkDTO {

    private Long farmId;
    private String farmName;
    private String scaleTier;
    private String scaleTierDescription;
    private Integer peerFarmCount;
    private YearMonth month;
    private BigDecimal farmTotalCost;
    private BigDecimal avgTotalCost;
    private BigDecimal farmCostPerJin;
    private BigDecimal avgCostPerJin;
    private List<CostBenchmarkItemDTO> items;
}
