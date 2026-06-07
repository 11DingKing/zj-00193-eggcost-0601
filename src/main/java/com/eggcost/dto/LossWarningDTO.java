package com.eggcost.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LossWarningDTO {

    private Long farmId;
    private String farmName;
    private Integer consecutiveLossMonths;
    private List<String> lossMonths;
    private String suggestion;
}
