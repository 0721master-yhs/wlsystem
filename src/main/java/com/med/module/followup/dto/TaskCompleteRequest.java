package com.med.module.followup.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 随访执行提交请求（F4-02 电话随访 / F4-03 门诊与上门随访）。
 * 必填校验（TC-F4-03）：随访方式、随访内容、服药依从性缺失时拒绝提交、不生成记录。
 */
@Data
public class TaskCompleteRequest {

    /** 电话随访/门诊随访/上门随访 */
    @NotBlank(message = "随访方式不能为空")
    @Size(max = 20, message = "随访方式取值不合法")
    private String followupWay;

    /** 随访内容（电话沟通要点 / 查体要点与结论） */
    @NotBlank(message = "随访内容不能为空")
    @Size(max = 2000, message = "随访内容长度不能超过 2000")
    private String content;

    /** 本次指标摘要（如：血压 135/85 mmHg） */
    @Size(max = 128, message = "指标摘要长度不能超过 128")
    private String metricSummary;

    /** 用药情况 */
    @Size(max = 128, message = "用药情况长度不能超过 128")
    private String medicationDesc;

    /** 规律/间断/不服药 */
    @NotBlank(message = "服药依从性不能为空")
    @Size(max = 10, message = "依从性取值不合法")
    private String compliance;

    /** 下次随访建议 */
    @Size(max = 500, message = "下次建议长度不能超过 500")
    private String nextAdvice;
}
