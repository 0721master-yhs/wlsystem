package com.med.module.alert.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 预警规则维护（F6-01），字段为空表示不修改。
 */
@Data
public class AlertRuleUpdateRequest {

    private BigDecimal upperLimit;
    private BigDecimal lowerLimit;
    private String level;
    private Integer windowDays;
}
