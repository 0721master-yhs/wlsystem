package com.med.module.alert.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 预警详情（含处置过程与响应时长）。
 */
@Data
public class AlertDetailVO extends AlertItemVO {

    private String handleNote;
    private LocalDateTime closedAt;
    private BigDecimal responseHours;
    private Integer escalateFlag;
}
