package com.med.module.followup.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 随访记录复核列表行（F4-05）：完整率 + 最新复核状态。
 */
@Data
public class RecordReviewVO {

    private Long recordId;
    private Long taskId;
    private Long patientId;
    private String patientName;
    private String patientNo;
    private LocalDate followupDate;
    private String followupWay;
    private String compliance;
    private String executorName;
    /** 记录完整率（4 个内容字段非空占比，百分比 25/50/75/100） */
    private int completeness;
    /** 最新复核状态：未复核/通过/退回修改 */
    private String reviewStatus;
    private String reviewNote;
    private LocalDateTime reviewedAt;
}
