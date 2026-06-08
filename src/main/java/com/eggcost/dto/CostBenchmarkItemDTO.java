package com.eggcost.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CostBenchmarkItemDTO {

    private String costType;
    private String costTypeName;
    private BigDecimal farmAmount;
    private BigDecimal farmProportion;
    private BigDecimal avgAmount;
    private BigDecimal avgProportion;
    private BigDecimal amountDiff;
    private BigDecimal proportionDiff;
    private Boolean higherThanAvg;
    private String suggestion;
}
