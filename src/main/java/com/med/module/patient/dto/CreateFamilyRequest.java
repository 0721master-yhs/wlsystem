package com.med.module.patient.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新增家属（F1-04）。
 */
@Data
public class CreateFamilyRequest {

    @NotBlank(message = "家属姓名不能为空")
    @Size(max = 32, message = "姓名不能超过 32 个字符")
    private String name;

    @NotBlank(message = "请选择与患者的关系")
    @Pattern(regexp = "配偶|子女|父母|其他", message = "关系取值不合法")
    private String relation;

    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    /** 是否主要照护人：1 是，0 否 */
    private Integer isCaregiver;

    /** 是否授权接收提醒并代反馈：1 是，0 否 */
    private Integer authorized;

    @Size(max = 128, message = "备注不能超过 128 个字符")
    private String remark;
}
