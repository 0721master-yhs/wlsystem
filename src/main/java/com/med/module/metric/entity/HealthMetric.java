package com.med.module.metric.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 指标记录（health_metric），F2 模块实体。
 */
@Data
public class HealthMetric {

    private Long id;
    private Long patientId;
    private Long diseaseId;
    private String metricType;

    /** 主值：血压为收缩压，其余为测量值 */
    private BigDecimal metricValue;

    /** 备用值：血压为舒张压，其余为空 */
    private BigDecimal metricValue2;

    private String unit;
    private LocalDate measureDate;
    private String measureWay;
    private Integer abnormalFlag;
    private Long recorderId;
    private Long alertId;
    private LocalDateTime createdAt;
}
