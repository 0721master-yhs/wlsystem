package com.med.module.followup.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改随访规范（F3-01）。
 */
@Data
public class UpdateSpecRequest {

    @Min(value = 7, message = "随访间隔不能少于 7 天")
    @Max(value = 365, message = "随访间隔不能超过 365 天")
    private Integer freqDays;

    @Pattern(regexp = "门诊随访|电话随访|上门随访|集中随访", message = "随访方式取值不合法")
    private String way;

    @Size(max = 200, message = "必查项目不能超过 200 个字符")
    private String items;

    @Min(value = 0, message = "enabled 只能为 0 或 1")
    @Max(value = 1, message = "enabled 只能为 0 或 1")
    private Integer enabled;
}
