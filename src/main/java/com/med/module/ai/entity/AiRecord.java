package com.med.module.ai.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 智能能力留痕（ai_record）。
 */
@Data
public class AiRecord {

    private Long id;
    private String capability;
    private Long patientId;
    private String inputDigest;
    private String output;
    private String basis;
    private Long durationMs;
    private String status;
    private String degradedReason;
    private Long confirmedBy;
    private LocalDateTime createdAt;
}
