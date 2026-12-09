package com.med.module.metric.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 季度对比中的重点患者（达标率偏低）。
 */
@Data
public class FocusItemVO {

    private Long patientId;
    private String patientName;
    private String riskLevel;
    private BigDecimal controlRate;
    private Integer count;
}
