package com.med.module.metric.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 趋势图数据点。
 */
@Data
public class TrendPointVO {

    private Long id;
    private LocalDate date;
    private BigDecimal value;
    private BigDecimal value2;
    private Integer abnormalFlag;
    private String measureWay;
}
