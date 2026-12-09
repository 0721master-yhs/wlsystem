package com.med.module.reminder.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 提醒设置视图对象：带患者与用药方案信息，对应列表页展示列。
 */
@Data
public class MedicationReminderVO {

    private Long id;
    private Long medicationId;
    private Long patientId;
    private String patientName;
    private String patientNo;
    private String drugName;
    private String dosage;
    private String freq;
    private LocalTime remindTime;
    private String remindType;
    private String receiver;
    private String receiverName;
    private String receiverPhone;
    private String status;
    private LocalDateTime createdAt;
}
