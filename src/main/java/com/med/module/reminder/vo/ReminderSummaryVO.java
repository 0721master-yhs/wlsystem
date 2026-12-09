package com.med.module.reminder.vo;

import lombok.Data;

/**
 * 提醒确认统计（F5-02）：今日发送/确认概况 + 近 30 天确认率。
 */
@Data
public class ReminderSummaryVO {

    /** 今日提醒条数 */
    private long todayTotal;
    /** 今日已确认 */
    private long todayConfirmed;
    /** 今日未确认 */
    private long todayUnconfirmed;
    /** 近 30 天确认率（百分比，无记录时为 0） */
    private int confirmRate30d;
}
