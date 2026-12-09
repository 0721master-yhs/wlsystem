package com.med.module.alert.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 预警记录（alert），F6 模块实体。
 */
@Data
public class AlertRecord {

    private Long id;
    private Long patientId;
    private String alertType;
    private String level;
    private String triggerReason;
    private LocalDate triggerDate;
    private Long handlerId;
    private String handleStatus;
    private String handleNote;
    private LocalDateTime deadline;
    private LocalDateTime closedAt;
    private Long metricId;
    private BigDecimal responseHours;
    private Integer escalateFlag;
    private LocalDateTime createdAt;
}
