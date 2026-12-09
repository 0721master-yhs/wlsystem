package com.med.module.followup.vo;

import lombok.Data;

import java.time.LocalDate;

/**
 * 失访识别结果 / 失访名单（F3-05）。
 */
@Data
public class LostFollowupVO {

    private Long planId;
    private Long patientId;
    private String patientNo;
    private String patientName;
    private String riskLevel;
    private Long diseaseId;
    private String diseaseName;

    /** 计划随访日期 */
    private LocalDate planDate;

    /** 超期天数 */
    private Integer overdueDays;

    private Long doctorId;
    private String doctorName;
    private String teamName;

    /** 频次文案（调整时回显） */
    private String freqText;

    /** 随访方式（调整时回显） */
    private String way;

    /** 计划状态 */
    private String planStatus;

    /** 患者当前状态 */
    private String patientStatus;
}
