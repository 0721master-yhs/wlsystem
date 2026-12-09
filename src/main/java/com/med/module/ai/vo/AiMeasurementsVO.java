package com.med.module.ai.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 解读引用的指标概况。
 */
@Data
public class AiMeasurementsVO {

    private Integer count;
    private BigDecimal controlRate;
    private BigDecimal fluctuation;
}
