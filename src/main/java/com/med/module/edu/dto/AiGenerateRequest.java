package com.med.module.edu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * AI 生成宣教入参（契约 §1.1）。
 */
@Data
public class AiGenerateRequest {

    @NotNull(message = "请选择患者")
    private Long patientId;

    /** 阅读难度：BASIC 基础 / ADVANCED 进阶 */
    @NotBlank(message = "请选择阅读难度")
    @Pattern(regexp = "BASIC|ADVANCED", message = "阅读难度只支持 BASIC / ADVANCED")
    private String difficulty;
}
