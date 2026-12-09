package com.med.module.followup.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * 调整随访计划（F3-04）。
 *
 * <p>至少需要修改一项；调整原因必填，用于留痕。</p>
 */
@Data
public class AdjustPlanRequest {

    /** 新的下次随访日期 */
    @FutureOrPresent(message = "下次随访日期不能早于今天")
    private LocalDate nextDate;

    /** 新的随访间隔天数 */
    @Min(value = 7, message = "随访间隔不能少于 7 天")
    @Max(value = 365, message = "随访间隔不能超过 365 天")
    private Integer freqDays;

    @Pattern(regexp = "门诊随访|电话随访|上门随访|集中随访", message = "随访方式取值不合法")
    private String way;

    @NotBlank(message = "请填写调整原因")
    @Size(max = 200, message = "调整原因不能超过 200 个字符")
    private String reason;
}
