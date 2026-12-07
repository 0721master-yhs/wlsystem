package com.med.module.patient.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改家属授权状态（F1-04）。
 */
@Data
public class UpdateFamilyRequest {

    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    @Min(value = 0, message = "isCaregiver 只能为 0 或 1")
    @Max(value = 1, message = "isCaregiver 只能为 0 或 1")
    private Integer isCaregiver;

    @Min(value = 0, message = "authorized 只能为 0 或 1")
    @Max(value = 1, message = "authorized 只能为 0 或 1")
    private Integer authorized;

    @Size(max = 128, message = "备注不能超过 128 个字符")
    private String remark;
}
