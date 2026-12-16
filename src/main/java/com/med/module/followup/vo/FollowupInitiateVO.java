package com.med.module.followup.vo;

import lombok.Data;

/**
 * 为患者发起随访的结果（健康档案 → 随访任务 的衔接）。
 */
@Data
public class FollowupInitiateVO {

    /** 生成的待执行任务 ID（已有待执行任务时为该任务 ID） */
    private Long taskId;

    private Long planId;
    private Long patientId;

    /** true：本次新建；false：本次未新建（该患者已有待执行任务） */
    private Boolean created;

    private String message;
}
