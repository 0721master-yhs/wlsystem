package com.med.module.edu.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

/**
 * 患者端阅读回执请求（F7-04）。
 */
@Data
public class ReadReceiptRequest {

    /** 本次阅读时长（秒，必须大于 0） */
    @NotNull(message = "阅读时长不能为空")
    @Positive(message = "阅读时长必须大于 0")
    private Integer durationSec;

    /** 代收人姓名（家属代收时由患者端回填，可空） */
    private String receiver;
}
