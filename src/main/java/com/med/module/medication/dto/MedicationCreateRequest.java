package com.med.module.medication.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * 用药登记请求（F5-01）。
 */
@Data
public class MedicationCreateRequest {

    @NotNull(message = "患者不能为空")
    private Long patientId;

    @NotBlank(message = "药品名称不能为空")
    @Size(max = 64, message = "药品名称长度不能超过 64")
    private String drugName;

    @NotBlank(message = "剂量不能为空")
    @Size(max = 32, message = "剂量长度不能超过 32")
    private String dosage;

    @NotBlank(message = "频次不能为空")
    @Size(max = 32, message = "频次长度不能超过 32")
    private String freq;

    @NotNull(message = "开始日期不能为空")
    private LocalDate startDate;

    /** 可选：结束日期（停药/换药时填写） */
    private LocalDate endDate;

    /** 可选：规律/间断/不服药 */
    @Size(max = 10, message = "依从性取值不合法")
    private String adherenceLevel;
}
