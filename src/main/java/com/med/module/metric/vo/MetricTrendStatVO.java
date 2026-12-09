package com.med.module.metric.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 趋势统计卡数据（与患者详情页的 MetricStatVO 区分命名）。
 */
@Data
public class MetricTrendStatVO {

    private Integer count;
    private BigDecimal avg;
    private BigDecimal avg2;
    private BigDecimal max;
    private BigDecimal min;
    private BigDecimal controlRate;
    private BigDecimal avgIntervalDays;
    private BigDecimal latest;
}
