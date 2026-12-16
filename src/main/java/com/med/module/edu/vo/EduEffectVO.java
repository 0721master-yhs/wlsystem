package com.med.module.edu.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 宣教效果评估结果（F7-05）。
 *
 * 口径（TC-F7-05）：以该资料最早一次推送时间为锚点，
 * 推送前 / 后各取 3 个自然月的指标达标率与差值（百分点）。
 */
@Data
public class EduEffectVO {

    /** 资料 edu_material.id */
    private Long materialId;

    /** 资料标题 */
    private String title;

    /** 适用病种名 */
    private String diseaseName;

    /** 锚点：该资料最早一次推送时间（yyyy-MM-dd） */
    private String pushedAt;

    /** 推送前 3 个自然月 */
    private Period before;

    /** 推送后 3 个自然月 */
    private Period after;

    /** 差值 = 推送后达标率 - 推送前达标率（百分点，一位小数） */
    private BigDecimal diff;

    /**
     * 数据来源标注：
     *  REAL = 真实指标数据（health_metric，口径见 EduEffectService 类注释）。
     */
    private String source;

    /** 单个对比区间的达标率 */
    @Data
    public static class Period {

        /** 区间起始月（yyyy-MM） */
        private String start;

        /** 区间结束月（yyyy-MM） */
        private String end;

        /** 达标率（%，一位小数）；区间内无测量记录时为 null（前端显示 —） */
        private BigDecimal rate;

        /** 样本数：区间内测量记录条数；无测量记录时为 null */
        private Integer sample;
    }
}
