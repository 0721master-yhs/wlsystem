package com.med.module.patient.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 患者家属（F1-04）。
 */
@Data
public class PatientFamilyVO {

    private Long id;
    private Long patientId;
    private String name;
    private String relation;
    private String phone;
    private Integer isCaregiver;
    private Integer authorized;
    private String remark;
    private LocalDateTime createdAt;
}
