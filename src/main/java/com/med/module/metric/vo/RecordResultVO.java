package com.med.module.metric.vo;

import lombok.Data;

/**
 * 指标录入结果（F2-01）：是否异常、关联预警与提示文案。
 */
@Data
public class RecordResultVO {

    private Long id;
    private Integer abnormalFlag;
    private Long alertId;
    private String level;
    private String message;
}
