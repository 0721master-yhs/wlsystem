package com.med.module.patient.vo;

import lombok.Data;

import java.util.List;

/**
 * 风险分层建议（F1-03）。
 */
@Data
public class RiskSuggestionVO {

    /** 当前分层 */
    private String currentLevel;

    /** 系统建议分层 */
    private String suggestedLevel;

    /** 总分 0-100 */
    private Integer totalScore;

    /** 是否与当前分层一致 */
    private Boolean sameAsCurrent;

    /** 各维度得分明细 */
    private List<RiskFactorVO> factors;

    /** 数据缺口提示，如「暂无指标记录，指标维度按 0 分计」 */
    private List<String> missingData;

    /**
     * 单个评分维度。
     */
    @Data
    public static class RiskFactorVO {
        /** 维度名称：指标 / 并发症 / 依从性 / 年龄病程 */
        private String name;
        /** 权重上限 */
        private Integer weight;
        /** 实际得分 */
        private Integer score;
        /** 计算依据说明 */
        private String detail;

        public RiskFactorVO() {
        }

        public RiskFactorVO(String name, Integer weight, Integer score, String detail) {
            this.name = name;
            this.weight = weight;
            this.score = score;
            this.detail = detail;
        }
    }
}
