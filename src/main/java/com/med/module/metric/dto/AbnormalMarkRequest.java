package com.med.module.metric.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 异常标记 / 取消异常（F2-03）。
 */
@Data
public class AbnormalMarkRequest {

    @NotNull(message = "异常标记不能为空")
    private Integer abnormalFlag;

    private String remark;
}
