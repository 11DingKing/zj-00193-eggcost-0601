package com.eggcost.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class MonthlyProductionRequest {

    private Long farmId;
    private Integer year;
    private Integer month;
    private BigDecimal eggProductionJin;
    private BigDecimal avgPricePerJin;
}
