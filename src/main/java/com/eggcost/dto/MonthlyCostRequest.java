package com.eggcost.dto;

import com.eggcost.enums.CostStatus;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class MonthlyCostRequest {

    private Long farmId;
    private Integer year;
    private Integer month;
    private BigDecimal feedCost;
    private BigDecimal laborCost;
    private BigDecimal vaccinationCost;
    private BigDecimal depreciationCost;
    private BigDecimal otherCost;
    private CostStatus status;
}
