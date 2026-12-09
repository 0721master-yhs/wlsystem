package com.med.module.edu.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 宣教推送记录 · 阅读反馈视图（对应 edu_push_record 表 + F7-04 扩展三列）。
 *
 * 基础列定义见 F7-03 的 EduPushRecord；本实体由 F7-04 读写
 * first_read_at / read_duration_sec / favorited 三列，独立成类，
 * 避免与 F7-03 的实体互相牵连。
 */
@Data
public class EduPushFeedback {

    /** 记录主键（回执 / 收藏按此定位） */
    private Long id;

    /** 推送批次号（同一次推送的所有记录共享） */
    private Long pushId;

    /** 资料 edu_material.id */
    private Long materialId;

    /** 患者 patient.id */
    private Long patientId;

    /** 推送时间 */
    private LocalDateTime pushedAt;

    /** 阅读状态：UNREAD 未读 / READ 已读 */
    private String status;

    /** 代收人（家属代收时患者端回执回填） */
    private String receiver;

    /** 首次阅读时间（空=未读，仅首次回执写入） */
    private LocalDateTime firstReadAt;

    /** 累计阅读时长（秒） */
    private Integer readDurationSec;

    /** 是否收藏：0 否 / 1 是 */
    private Integer favorited;
}
