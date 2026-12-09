package com.med.module.ai.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 趋势解读请求（F2-05）。
 */
@Data
public class AiTrendRequest {

    @NotNull(message = "患者不能为空")
    private Long patientId;

    private Long diseaseId;
}
