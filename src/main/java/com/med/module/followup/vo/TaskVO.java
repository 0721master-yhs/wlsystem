package com.med.module.followup.vo;

import lombok.Data;

import java.time.LocalDate;

/**
 * 随访任务视图对象（F4-01）：清单页展示列，含逾期天数。
 */
@Data
public class TaskVO {

    private Long id;
    private Long patientId;
    private String patientName;
    private String patientNo;
    private String gender;
    private LocalDate birthday;
    private Integer age;
    private String riskLevel;
    private String diseaseName;
    /** 首次随访/常规随访/专项随访 */
    private String taskType;
    private LocalDate planDate;
    private String followupWay;
    private Long executorId;
    private String executorName;
    /** 待执行/已完成 */
    private String status;
    /** 逾期天数（仅待执行且计划日期已过时非空） */
    private Integer overdueDays;
}
