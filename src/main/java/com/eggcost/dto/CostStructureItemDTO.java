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
public class CostStructureItemDTO {

    private String costType;
    private String costTypeName;
    private BigDecimal amount;
    private BigDecimal proportion;
    private BigDecimal costPerJin;
}
