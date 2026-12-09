package com.med.module.alert.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 预警列表项。
 */
@Data
public class AlertItemVO {

    private Long id;
    private Long patientId;
    private String patientName;
    private String alertType;
    private String level;
    private String triggerReason;
    private LocalDate triggerDate;
    private String handlerName;
    private String handleStatus;
    private LocalDateTime deadline;
    private Long metricId;

    /** 1 = 已超时未闭环 */
    private Integer overdue;
}
