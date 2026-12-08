package com.med.module.followup.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 随访计划（F3-02）。
 */
@Data
public class PlanVO {

    private Long id;
    private Long patientId;
    private String patientNo;
    private String patientName;
    private String riskLevel;
    private Long diseaseId;
    private String diseaseName;
    private String planYear;
    /** 频次文案，如「每 60 天」 */
    private String freqText;
    private String way;
    private LocalDate nextDate;
    private Long doctorId;
    private String doctorName;
    private String status;
    private LocalDateTime createdAt;

    /** 是否已逾期（next_date 早于今天且状态执行中） */
    private Boolean overdue;
}
