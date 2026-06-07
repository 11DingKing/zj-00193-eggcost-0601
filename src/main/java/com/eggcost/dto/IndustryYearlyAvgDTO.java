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
public class IndustryYearlyAvgDTO {

    private Integer year;
    private BigDecimal avgProfitPerJin;
    private BigDecimal avgCostPerJin;
    private BigDecimal avgPricePerJin;
    private Integer farmCount;
}
