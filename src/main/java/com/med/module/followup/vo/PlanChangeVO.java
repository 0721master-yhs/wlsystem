package com.med.module.followup.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 随访计划调整记录（F3-04）。
 */
@Data
public class PlanChangeVO {

    private Long id;
    private Long planId;
    private Long patientId;
    private LocalDate fromDate;
    private LocalDate toDate;
    private String fromFreq;
    private String toFreq;
    private String fromWay;
    private String toWay;
    private String reason;
    private String operator;
    private LocalDateTime createdAt;
}
