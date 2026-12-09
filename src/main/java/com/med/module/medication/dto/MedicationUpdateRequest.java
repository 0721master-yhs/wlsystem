package com.med.module.medication.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * 用药方案调整请求：改剂量/频次/结束日期/依从性（F5-01 范围内仅登记信息维护）。
 */
@Data
public class MedicationUpdateRequest {

    @Size(max = 32, message = "剂量长度不能超过 32")
    private String dosage;

    @Size(max = 32, message = "频次长度不能超过 32")
    private String freq;

    private LocalDate endDate;

    /** 规律/间断/不服药 */
    @Size(max = 10, message = "依从性取值不合法")
    private String adherenceLevel;
}
