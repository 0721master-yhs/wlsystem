package com.med.module.patient.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 为自己申请跨团队调阅授权（F1-05）。
 *
 * <p>演示阶段由申请人在系统中登记用途与时限，相当于“患者/管理员授权”的落地记录；
 * 正式上线可改为由患者或管理员在移动端确认。</p>
 */
@Data
public class CreateAccessGrantRequest {

    @NotBlank(message = "请填写调阅用途")
    @Size(max = 100, message = "用途不能超过 100 个字符")
    private String purpose;

    /** 授权有效小时数，默认 24，最长 72 */
    @Min(value = 1, message = "有效期至少 1 小时")
    @Max(value = 72, message = "有效期最长 72 小时")
    private Integer hours;
}
