package com.med.module.metric.vo;

import lombok.Data;

import java.util.List;

/**
 * 单指标趋势（F2-02）：数据点 + 统计 + 叠加事件 + 阈值。
 */
@Data
public class MetricTrendVO {

    private String metricType;
    private String unit;
    private List<TrendPointVO> points;
    private MetricTrendStatVO stat;
    private TrendOverlaysVO overlays;
    private ThresholdVO threshold;
}
