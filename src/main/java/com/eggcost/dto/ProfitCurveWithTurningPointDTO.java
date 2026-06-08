package com.eggcost.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.YearMonth;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProfitCurveWithTurningPointDTO {

    private Long farmId;
    private String farmName;
    private YearMonth turningPointMonth;
    private Boolean hasTurningPoint;
    private List<MonthlyProfitDTO> profitCurve;
}
