package com.med.module.metric.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 季度达标率对比（F2-04）：团队 vs 辖区 + 重点名单。
 */
@Data
public class MetricCompareVO {

    private String quarter;
    private String diseaseName;
    private BigDecimal teamRate;
    private BigDecimal districtRate;
    private Integer total;
    private Integer controlled;
    private List<FocusItemVO> focusList;
}
