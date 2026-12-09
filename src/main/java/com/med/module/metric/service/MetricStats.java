package com.med.module.metric.service;

import com.med.module.metric.entity.HealthMetric;
import lombok.Data;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

/**
 * 指标序列统计：次数、均值、最大值、最小值、达标率、平均测量间隔与波动幅度。
 * 趋势页、季度对比与 AI 解读共用同一套计算口径。
 */
@Data
public class MetricStats {

    private int count;
    private BigDecimal avg;
    private BigDecimal avg2;
    private BigDecimal max;
    private BigDecimal min;
    private BigDecimal controlRate;
    private BigDecimal avgIntervalDays;
    private BigDecimal fluctuation;
    private BigDecimal latest;

    public static MetricStats of(List<HealthMetric> metrics) {
        MetricStats stats = new MetricStats();
        if (metrics == null || metrics.isEmpty()) {
            stats.setCount(0);
            return stats;
        }
        List<HealthMetric> sorted = metrics.stream()
                .sorted(Comparator.comparing(HealthMetric::getMeasureDate)
                        .thenComparing(HealthMetric::getId))
                .toList();
        int count = sorted.size();
        double sum = 0;
        double sum2 = 0;
        int value2Count = 0;
        double sumSq = 0;
        double max = Double.MIN_VALUE;
        double min = Double.MAX_VALUE;
        long controlled = 0;
        for (HealthMetric metric : sorted) {
            double value = metric.getMetricValue().doubleValue();
            sum += value;
            sumSq += value * value;
            max = Math.max(max, value);
            min = Math.min(min, value);
            if (metric.getMetricValue2() != null) {
                sum2 += metric.getMetricValue2().doubleValue();
                value2Count++;
            }
            if (MetricRules.isControlled(metric.getMetricType(), metric.getMetricValue(), metric.getMetricValue2())) {
                controlled++;
            }
        }
        double mean = sum / count;
        double std = Math.sqrt(Math.max(sumSq / count - mean * mean, 0));

        stats.setCount(count);
        stats.setAvg(scale(mean));
        stats.setAvg2(value2Count == 0 ? null : scale(sum2 / value2Count));
        stats.setMax(scale(max));
        stats.setMin(scale(min));
        stats.setControlRate(scale(controlled * 100.0 / count));
        stats.setFluctuation(mean == 0 ? BigDecimal.ZERO : scale(std / mean * 100));
        if (count > 1) {
            long days = ChronoUnit.DAYS.between(sorted.get(0).getMeasureDate(),
                    sorted.get(count - 1).getMeasureDate());
            stats.setAvgIntervalDays(scale(days * 1.0 / (count - 1)));
        }
        stats.setLatest(scale(sorted.get(count - 1).getMetricValue().doubleValue()));
        return stats;
    }

    private static BigDecimal scale(double value) {
        return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP);
    }
}
