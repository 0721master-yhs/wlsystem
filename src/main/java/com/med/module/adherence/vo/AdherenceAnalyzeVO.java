package com.med.module.adherence.vo;

import lombok.Data;

import java.time.LocalDate;

/**
 * 依从性分析结果（F5-04）：规则引擎生成，智能建议仅供参考，护士确认后执行。
 */
@Data
public class AdherenceAnalyzeVO {

    private Long patientId;
    private String patientName;
    private String patientNo;

    /** 当前依从性等级（最近一次记录的计算结果，未记录时为 null） */
    private String currentLevel;

    /** 近 30 天提醒确认率（百分比，无记录时为 null） */
    private Integer confirmRate30d;
    private long reminderTotal30d;
    private long reminderConfirmed30d;

    /** 最近一次依从性记录 */
    private LocalDate lastRecordDate;
    private Integer lastMissedCount;
    private Boolean lastStopFlag;

    /** 最近一次随访的服药依从描述 */
    private LocalDate lastFollowupDate;
    private String lastFollowupCompliance;
    private String lastFollowupMedicationDesc;

    /** 血压变化描述（无数据时为 null） */
    private String metricText;

    /** 原因归类 */
    private String reasonCategory;
    /** 沟通建议 */
    private String suggestion;
    /** 智能生成标识（前端免责展示用） */
    private boolean aiGenerated = true;
}
