package com.med.module.patient.vo;

import lombok.Data;

import java.time.LocalDate;

/**
 * 指标统计（供 F1-03 评分使用）。
 */
@Data
public class MetricStatVO {

    /** 统计窗口内测量次数 */
    private Integer total;

    /** 其中异常次数 */
    private Integer abnormal;

    /** 最近一次测量日期 */
    private LocalDate lastMeasureDate;
}
