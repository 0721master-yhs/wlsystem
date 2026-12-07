package com.med.module.patient.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * 为患者登记一个病种（F1-02）。
 */
@Data
public class AddPatientDiseaseRequest {

    @NotNull(message = "病种不能为空")
    private Long diseaseId;

    /** 确诊日期，可不填 */
    @PastOrPresent(message = "确诊日期不能晚于今天")
    private LocalDate confirmedAt;

    /** 并发症说明，可不填 */
    @Size(max = 128, message = "并发症说明不能超过 128 个字符")
    private String complication;
}
