package com.med.module.alert.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDate;

/**
 * 预警处置（F6-04）：闭环必须填写处置说明；可顺带生成复诊随访任务。
 */
@Data
public class AlertHandleRequest {

    @NotBlank(message = "处置状态不能为空")
    private String handleStatus;

    private String handleNote;

    /** 下次随访/复诊日期，填写后自动生成一条待执行随访任务 */
    private LocalDate nextPlanDate;

    private Boolean needReferral;
}
