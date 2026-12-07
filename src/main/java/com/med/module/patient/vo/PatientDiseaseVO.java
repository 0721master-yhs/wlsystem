package com.med.module.patient.vo;

import lombok.Data;

import java.time.LocalDate;

/**
 * 患者已登记病种（F1-02 病种登记列表项）。
 */
@Data
public class PatientDiseaseVO {

    /** patient_disease.id */
    private Long id;

    private Long diseaseId;
    private String diseaseCode;
    private String diseaseName;

    /** 确诊日期 */
    private LocalDate confirmedAt;

    /** 并发症说明 */
    private String complication;
}
