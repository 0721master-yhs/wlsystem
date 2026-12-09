package com.med.module.alert.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 预警闭环统计（F6-05）。
 */
@Data
public class AlertStatisticsVO {

    private Integer total;
    private Integer closed;
    private BigDecimal closureRate;
    private BigDecimal avgResponseHours;
    private List<LevelStatVO> byLevel;
    private List<TypeStatVO> byType;
}
