package com.med.module.adherence.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 服药依从性记录视图对象：带患者与用药方案信息。
 */
@Data
public class AdherenceRecordVO {

    private Long id;
    private Long medicationId;
    private Long patientId;
    private String patientName;
    private String patientNo;
    private String drugName;
    private String dosage;
    private String freq;
    private LocalDate recordDate;
    private Integer missedCount;
    private Boolean stopFlag;
    private String missedDetail;
    private String levelResult;
    private String ruleBasis;
    private LocalDateTime createdAt;
}
