package com.med.module.followup.vo;

import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 随访计划建议（F3-03）。
 *
 * <p>规则版建议引擎输出：由「风险分层 + 规范基线 + 近 30 天指标/预警 + 依从性 + 上次随访 + 失访史」
 * 推算出建议的随访间隔、方式与日期，并给出可解释的依据列表。</p>
 */
@Data
public class PlanSuggestionVO {

    private Long patientId;
    private String patientName;
    private String patientNo;
    private String riskLevel;
    private Long diseaseId;
    private String diseaseName;

    /** 规范基线间隔（来自 followup_spec） */
    private Integer baseFreqDays;

    /** 建议间隔天数 */
    private Integer suggestedFreqDays;

    /** 建议随访方式 */
    private String suggestedWay;

    /** 建议下次随访日期 */
    private LocalDate suggestedDate;

    /** 优先级：高/中/低 */
    private String priority;

    /** 依据明细 */
    private List<Factor> factors;

    /** 一句话结论 */
    private String summary;

    /** 是否 AI 生成（规则版固定 false，接入大模型后置 true） */
    private boolean aiGenerated = false;

    /** 建议版本，便于留痕与后续对比 */
    private String ruleVersion = "F3-03-rule-v1";

    @Data
    public static class Factor {
        /** 因素名，如 风险分层 */
        private String name;
        /** 影响：收紧/放宽/不变 */
        private String impact;
        /** 依据说明 */
        private String detail;
        /** 该因素作用后的间隔 */
        private Integer freqAfter;

        public Factor() {
        }

        public Factor(String name, String impact, String detail, Integer freqAfter) {
            this.name = name;
            this.impact = impact;
            this.detail = detail;
            this.freqAfter = freqAfter;
        }
    }
}
