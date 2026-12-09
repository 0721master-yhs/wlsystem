package com.med.module.medication.vo;

import lombok.Data;

import java.time.LocalDate;

/**
 * 用药记录视图对象：带患者基本信息，对应列表页展示列。
 */
@Data
public class MedicationVO {

    private Long id;
    private Long patientId;
    private String patientName;
    private String patientNo;
    private String riskLevel;
    private String drugName;
    private String dosage;
    private String freq;
    private LocalDate startDate;
    private LocalDate endDate;
    private String adherenceLevel;
}
