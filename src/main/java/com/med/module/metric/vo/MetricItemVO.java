package com.med.module.metric.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 指标分页列表项。
 */
@Data
public class MetricItemVO {

    private Long id;
    private Long patientId;
    private String metricType;
    private BigDecimal value;
    private BigDecimal value2;
    private String unit;
    private LocalDate measureDate;
    private String measureWay;
    private Integer abnormalFlag;
    private String recorderName;
}
