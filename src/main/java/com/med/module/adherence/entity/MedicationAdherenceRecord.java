package com.med.module.adherence.entity;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 服药依从性记录实体，对应表 medication_adherence_record。
 */
@Data
public class MedicationAdherenceRecord {

    private Long id;
    private Long medicationId;
    private Long patientId;
    /** 记录日期（随访日） */
    private LocalDate recordDate;
    /** 近 30 天漏服次数 */
    private Integer missedCount;
    /** 是否自行停药 */
    private Boolean stopFlag;
    /** 漏服/停药情况描述 */
    private String missedDetail;
    /** 规则计算结果：规律/间断/不服药 */
    private String levelResult;
    /** 计算依据说明 */
    private String ruleBasis;
    private LocalDateTime createdAt;
}
