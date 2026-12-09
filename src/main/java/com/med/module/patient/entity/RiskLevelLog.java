package com.med.module.patient.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 风险分层变更记录（F1-03）。
 */
@Data
public class RiskLevelLog {

    private Long id;
    private Long patientId;
    private String fromLevel;
    private String toLevel;
    private Integer totalScore;
    private String factorJson;
    private String reason;
    private String operator;
    private Long operatorId;
    private LocalDateTime createdAt;
}
