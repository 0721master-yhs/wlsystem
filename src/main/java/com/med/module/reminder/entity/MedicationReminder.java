package com.med.module.reminder.entity;

import lombok.Data;

import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 用药提醒设置实体，对应表 medication_reminder。
 */
@Data
public class MedicationReminder {

    private Long id;
    private Long medicationId;
    private Long patientId;
    /** 提醒时间点（按患者作息每行一个时间） */
    private LocalTime remindTime;
    /** 短信+微信/仅短信/电话外呼 */
    private String remindType;
    /** 患者本人/授权家属 */
    private String receiver;
    /** 家属姓名（接收人为家属时填写） */
    private String receiverName;
    private String receiverPhone;
    /** 启用/停用 */
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
