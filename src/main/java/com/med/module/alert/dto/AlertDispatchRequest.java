package com.med.module.alert.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 预警分派（F6-03）。
 */
@Data
public class AlertDispatchRequest {

    @NotNull(message = "处置人不能为空")
    private Long handlerId;

    /** 为空时按等级自动计算处置时限 */
    private LocalDateTime deadline;
}
