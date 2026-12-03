package com.med.module.reminder.entity;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 用药提醒发送/确认记录实体，对应表 medication_reminder_record。
 */
@Data
public class MedicationReminderRecord {

    private Long id;
    private Long reminderId;
    private Long patientId;
    private LocalDate remindDate;
    private LocalTime remindTime;
    /** 未确认/已确认 */
    private String confirmStatus;
    /** 确认反馈时间 */
    private LocalDateTime confirmTime;
    /** 患者本人/授权家属 */
    private String confirmBy;
    private LocalDateTime createdAt;
}
