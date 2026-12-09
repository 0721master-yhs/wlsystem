package com.med.module.patient.vo;

import lombok.Data;

/**
 * 导入时按医生工号定位签约医生（F1-06 导入导出）。
 */
@Data
public class DoctorBriefVO {

    private Long id;
    private String doctorNo;
    private String name;
    private String teamName;
    private String status;
}
