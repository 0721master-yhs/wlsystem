package com.med.module.patient.vo;

import lombok.Data;

/**
 * 档案汇总：按团队 × 风险分层计数，用于「导出统计报表」（F1-06 导入导出）。
 */
@Data
public class TeamRiskSummaryVO {

    private String teamName;
    private String riskLevel;
    private long total;
}
