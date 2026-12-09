package com.med.module.alert.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 预警规则（F6-01）。
 */
@Data
public class AlertRuleVO {

    private Long id;
    private Long diseaseId;
    private String diseaseName;
    private String alertType;
    private String metricType;
    private BigDecimal upperLimit;
    private BigDecimal lowerLimit;
    private String level;
    private Integer windowDays;
    private String status;
}
