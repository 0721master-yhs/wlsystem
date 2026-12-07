package com.med.module.patient.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 医生确认 / 调整风险分层（F1-03）。
 */
@Data
public class UpdateRiskLevelRequest {

    @NotBlank(message = "请选择分层")
    @Pattern(regexp = "低危|中危|高危|极高危", message = "分层取值不合法")
    private String riskLevel;

    /** 变更原因；与系统建议不一致时应说明 */
    @Size(max = 200, message = "变更原因不能超过 200 个字符")
    private String reason;
}
