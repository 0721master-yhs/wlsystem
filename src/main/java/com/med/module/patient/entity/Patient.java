package com.med.module.patient.entity;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 患者档案（对应 patient 表）。
 */
@Data
public class Patient {

    /** 主键 */
    private Long id;

    /** 辖区唯一档案号，如 PT-2026-0001 */
    private String patientNo;

    /** 姓名 */
    private String name;

    /** 性别：男 / 女 */
    private String gender;

    /** 出生日期，用于计算年龄 */
    private LocalDate birthday;

    /** 所属社区与门牌号 */
    private String address;

    /** 签约家庭医生 doctor.id */
    private Long doctorId;

    /** 风险分层：低危 / 中危 / 高危 / 极高危 */
    private String riskLevel;

    /** 是否签约：1 是，0 否 */
    private Integer signFlag;

    /** 状态：在管 / 转出 / 死亡 */
    private String status;

    private LocalDateTime createdAt;
}
