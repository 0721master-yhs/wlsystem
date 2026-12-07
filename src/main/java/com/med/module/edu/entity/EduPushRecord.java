package com.med.module.edu.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 宣教推送记录（对应 edu_push_record 表，F7-03）。
 */
@Data
public class EduPushRecord {

    /** 主键 */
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

    /** 代收人（家属代收时回填） */
    private String receiver;
}
