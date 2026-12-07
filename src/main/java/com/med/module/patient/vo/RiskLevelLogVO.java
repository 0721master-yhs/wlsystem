package com.med.module.patient.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 风险分层变更记录（F1-03 留痕）。
 */
@Data
public class RiskLevelLogVO {

    private Long id;
    private Long patientId;
    private String fromLevel;
    private String toLevel;
    private Integer totalScore;
    private String reason;
    private String operator;
    private LocalDateTime createdAt;
}
