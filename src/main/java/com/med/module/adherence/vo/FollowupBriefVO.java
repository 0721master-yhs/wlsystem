package com.med.module.adherence.vo;

import lombok.Data;

import java.time.LocalDate;

/**
 * 最近一次随访记录摘要（F5-04 分析输入）。
 */
@Data
public class FollowupBriefVO {

    private LocalDate followupDate;
    /** 依从性：规律/间断/不服药 */
    private String compliance;
    /** 随访中的用药描述 */
    private String medicationDesc;
}
