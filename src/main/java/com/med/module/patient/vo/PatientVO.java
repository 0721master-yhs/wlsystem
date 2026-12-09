package com.med.module.patient.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 患者档案列表项（列表页展示用，含签约医生姓名、年龄与病种）。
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

    /** 签约医生所属团队，用于调阅范围校验（F1-05） */
    private String doctorTeam;

    /** 已登记病种名称，多病种用顿号连接，如「高血压、2 型糖尿病」 */
    private String diseaseNames;

    private String riskLevel;
    private Integer signFlag;
    private String status;
    private LocalDateTime createdAt;
}
