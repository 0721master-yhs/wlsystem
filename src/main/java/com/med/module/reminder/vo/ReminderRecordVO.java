package com.med.module.reminder.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 提醒发送/确认记录视图对象。
 */
@Data
public class ReminderRecordVO {

    private Long id;
    private Long reminderId;
    private Long patientId;
    private String patientName;
    private String patientNo;
    private LocalDate remindDate;
    private LocalTime remindTime;
    private String remindType;
    private String receiver;
    private String confirmStatus;
    private LocalDateTime confirmTime;
    private String confirmBy;
}
