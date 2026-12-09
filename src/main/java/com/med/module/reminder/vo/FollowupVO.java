package com.med.module.reminder.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * 漏服药跟进名单条目（F5-05）：最近 3 次提醒全部未确认的在管患者。
 */
@Data
public class FollowupVO {

    private Long patientId;
    private String patientName;
    private String patientNo;
    /** 最近连续未确认条数 */
    private long unconfirmedCount;
    /** 最近一次提醒日期 */
    private LocalDate lastRemindDate;
    private LocalTime lastRemindTime;
    /** 最近一次提醒的方式与接收人（便于电话核实） */
    private String remindType;
    private String receiver;
    private String receiverName;
    private String receiverPhone;
}
