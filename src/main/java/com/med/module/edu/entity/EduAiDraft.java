package com.med.module.edu.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI 宣教生成草稿（对应 edu_ai_draft 表，F7-02）。
 */
@Data
public class EduAiDraft {

    /** 主键，即契约中的 aiGenId */
    private Long id;

    /** 患者 patient.id */
    private Long patientId;

    /** 阅读难度：BASIC 基础 / ADVANCED 进阶 */
    private String difficulty;

    /** 生成内容（含智能生成标注行，≤300 字） */
    private String content;

    /** 状态：DRAFT 草稿 / APPROVED 已审核推送 */
    private String status;

    /** 审核通过后生成的资料 edu_material.id */
    private Long materialId;

    /** 审核通过后的推送记录 edu_push_record.id */
    private Long recordId;

    /** 操作人 sys_user.id */
    private Long creatorId;

    /** 生成时间 */
    private LocalDateTime createdAt;
}
