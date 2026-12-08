package com.med.module.followup.vo;

import lombok.Data;

import java.time.LocalDate;

/**
 * 上次随访记录摘要（F4-02 执行表单展示：上次随访结论）。
 */
@Data
public class LastRecordVO {

    private Long id;
    private LocalDate followupDate;
    private String followupWay;
    private String content;
    private String metricSummary;
    private String medicationDesc;
    /** 规律/间断/不服药 */
    private String compliance;
    private String nextAdvice;
}
