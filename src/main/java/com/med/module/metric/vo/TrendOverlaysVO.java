package com.med.module.metric.vo;

import lombok.Data;

import java.util.List;

/**
 * 趋势图叠加事件集合。
 */
@Data
public class TrendOverlaysVO {

    private List<TrendOverlayVO> medications;
    private List<TrendOverlayVO> followups;
}
