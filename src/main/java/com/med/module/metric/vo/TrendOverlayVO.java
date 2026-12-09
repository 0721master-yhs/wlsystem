package com.med.module.metric.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * 趋势图叠加事件（用药开始、随访记录）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TrendOverlayVO {

    private LocalDate date;
    private String label;
}
