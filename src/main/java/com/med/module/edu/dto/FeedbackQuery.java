package com.med.module.edu.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 阅读反馈查询条件（F7-04）：未读名单、推送批次反馈列表共用。
 */
@Data
public class FeedbackQuery {

    /** 推送批次号（可选） */
    private Long pushId;

    /** 患者ID（可选） */
    private Long patientId;

    /** 只查早于该时间推送的记录（可选） */
    private LocalDateTime pushedBefore;
}
