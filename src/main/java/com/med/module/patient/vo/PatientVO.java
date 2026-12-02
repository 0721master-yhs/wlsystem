package com.med.module.patient.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 患者档案列表项（列表页展示用，含签约医生姓名与年龄）。
 */
@Data
public class PatientVO {

    private Long id;
    private String patientNo;
    private String name;
    private String gender;
    private LocalDate birthday;

    /** 由出生日期计算，未填生日时为 null */
    private Integer age;

    private String address;
    private Long doctorId;
    private String doctorName;
    private String riskLevel;
    private Integer signFlag;
    private String status;
    private LocalDateTime createdAt;
}
