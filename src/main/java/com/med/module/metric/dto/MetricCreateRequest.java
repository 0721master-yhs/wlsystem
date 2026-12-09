package com.med.module.metric.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 指标录入请求（F2-01）。血压需同时传 value（收缩压）与 value2（舒张压）。
 */
@Data
public class MetricCreateRequest {

    @NotNull(message = "患者不能为空")
    private Long patientId;

    /** 未传时取患者第一个已登记病种 */
    private Long diseaseId;

    @NotBlank(message = "指标类型不能为空")
    private String metricType;

    @NotNull(message = "指标值不能为空")
    private BigDecimal value;

    private BigDecimal value2;

    @NotBlank(message = "计量单位不能为空")
    private String unit;

    @NotNull(message = "测量日期不能为空")
    private LocalDate measureDate;

    private String measureWay;
}
