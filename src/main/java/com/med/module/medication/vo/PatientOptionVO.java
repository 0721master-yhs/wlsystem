package com.med.module.medication.vo;

import lombok.Data;

/**
 * 登记用药时的患者下拉选项（只读查询 patient 表，避免依赖 F1 模块接口）。
 */
@Data
public class PatientOptionVO {

    private Long id;
    private String patientNo;
    private String name;
    private String riskLevel;
}
