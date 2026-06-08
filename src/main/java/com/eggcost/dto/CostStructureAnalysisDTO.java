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
public class CostStructureAnalysisDTO {

    private Long farmId;
    private String farmName;
    private YearMonth month;
    private BigDecimal totalCost;
    private BigDecimal eggProductionJin;
    private BigDecimal totalCostPerJin;
    private List<CostStructureItemDTO> items;
}
