package com.med.module.ai.vo;

import lombok.Data;

import java.util.List;

/**
 * 趋势解读结果（F2-05）。status=DEGRADED 表示智能服务未启用，内容为规则解读。
 */
@Data
public class AiTrendVO {

    private String capability = "trendExplain";
    private String status;
    private String content;
    private String warning;
    private String degradedReason;
    private Boolean confirmRequired;
    private Long durationMs;
    private Long recordId;
    private List<AiBasisVO> basis;
    private AiSuggestionVO suggestion;
    private AiMeasurementsVO measurements;
}
