package com.med.module.adherence.vo;

import lombok.Data;

/**
 * 依从性等级计算预览（F5-03）：输入随访情况 + 后端取数，输出建议等级与依据。
 */
@Data
public class AdherenceCalcVO {

    private Long medicationId;
    private Long patientId;
    private String patientName;
    private String drugName;

    /** 近 30 天提醒记录总数（来自 F5-02 提醒确认记录） */
    private long reminderTotal30d;
    /** 近 30 天提醒已确认数 */
    private long reminderConfirmed30d;
    /** 近 30 天提醒确认率（百分比，无记录时为 null） */
    private Integer confirmRate30d;

    /** 本次随访录入：近 30 天漏服次数 */
    private Integer missedCount;
    /** 本次随访录入：是否自行停药 */
    private Boolean stopFlag;

    /** 规则计算结果：规律/间断/不服药 */
    private String suggestedLevel;
    /** 计算依据说明 */
    private String ruleBasis;
}
