package com.med.module.edu.service;

import java.math.BigDecimal;

/**
 * F7-05 效果评估静态 mock 数据（集中文件）。
 *
 * 背景：达标率数据依赖唐鑫的指标接口（F2），尚未就绪；
 * 本文件提供按 materialId 稳定的伪随机演示值，同一资料每次查询结果一致，便于演示与 TC-F7-05 执行。
 * ⚠️ 指标接口就绪后：整体删除本文件，改由 EduEffectService 调用指标接口计算真实达标率，
 *    并把 VO.source 从 "MOCK" 改为 "METRIC"。除本文件与 service 中的赋值点外，其余代码无需变动。
 */
public final class EduEffectMockData {

    /** VO.source 取值：静态演示数据 */
    public static final String SOURCE_MOCK = "MOCK";

    private EduEffectMockData() {
    }

    /**
     * 按资料 id 稳定生成演示达标率。
     * 推送后达标率恒高于推送前（宣教正向效果），差值 +4 ~ +8 百分点。
     *
     * @param materialId 资料 id
     * @return [推送前达标率, 推送后达标率, 样本患者数]
     */
    public static MockRates rates(long materialId) {
        int h = (int) (Math.abs(materialId * 2654435761L) % 100);
        int before = 52 + h % 12;        // 52 ~ 63 %
        int after = before + 4 + h % 5;  // 推送后 +4 ~ +8 pt
        int sample = 38 + h % 15;        // 38 ~ 52 人
        return new MockRates(before, after, sample);
    }

    /** 一组演示数值（rate 单位为 %，service 侧用 MockRates.rate(BigDecimal) 转一位小数） */
    public record MockRates(int beforeRate, int afterRate, int sample) {

        /** 整数百分率转一位小数 BigDecimal */
        public static BigDecimal rate(int value) {
            return BigDecimal.valueOf(value).setScale(1);
        }
    }
}
