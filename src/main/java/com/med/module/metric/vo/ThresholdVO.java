package com.med.module.metric.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 指标阈值（前端画目标线用）。
 */
@Data
public class ThresholdVO {

    private BigDecimal upper;
    private BigDecimal upper2;
    private BigDecimal lower;
    private BigDecimal lower2;
}
