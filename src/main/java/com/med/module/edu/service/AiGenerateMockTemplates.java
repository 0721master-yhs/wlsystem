package com.med.module.edu.service;

import org.springframework.stereotype.Component;

/**
 * AI 宣教文案模板（mock，集中文件）。
 *
 * 唐鑫的 AiAssistService 就绪前，用固定模板文案按基础/进阶两档生成；
 * 就绪后仅需将取数点替换为真实服务调用，其余代码零改动（契约 §1.1 规则 2）。
 * 口径：正文 + 标注行 ≤300 字（TC-F7-02），标注行固定不可省略。
 */
@Component
public class AiGenerateMockTemplates {

    /** 智能生成标注行（固定拼接，不计入可编辑正文） */
    static final String DISCLAIMER = "——本文由智能生成，仅供参考，不能替代医生诊疗。";

    /** 基础档正文（不含患者称呼与标注行） */
    private static final String BASIC_BODY =
            "高血压患者请注意：请每天早晚各测一次血压并记录，测量前静坐 5 分钟。"
                    + "坚持按医嘱服药，不要自行增减药量或停药。"
                    + "饮食上少盐少油，每天食盐不超过 5 克，多吃新鲜蔬菜水果，戒烟限酒。"
                    + "适度运动，如散步、太极拳，每次 30 分钟左右。"
                    + "如出现头晕、头痛、胸闷等不适，请及时联系家庭医生或到门诊就诊。";

    /** 进阶档正文（表述深度更高，总字数仍 ≤300） */
    private static final String ADVANCED_BODY =
            "高血压管理要点：一、监测：每日早晚固定时段测量血压并记录，取平均值评估趋势；"
                    + "二、用药：严格按医嘱服用降压药，避免自行调整剂量或停药，漏服时不要双倍补服；"
                    + "三、生活方式：每日食盐控制在 5 克以内，减少腌制食品，每周进行 150 分钟中等强度有氧运动；"
                    + "四、随访：定期复查血脂、血糖与心电图。"
                    + "若血压持续偏高或出现头晕、胸闷、视物模糊，请尽快就医。";

    /**
     * 生成宣教内容：称呼 + 正文 + 标注行。
     *
     * @param difficulty  BASIC / ADVANCED
     * @param patientName 患者姓名（个性化称呼）
     * @return 完整内容，≤300 字（含标注行）
     */
    public String content(String difficulty, String patientName) {
        String body = "ADVANCED".equals(difficulty) ? ADVANCED_BODY : BASIC_BODY;
        String full = "您好，" + patientName + "：" + body + DISCLAIMER;
        // 模板超长时截断正文并保留标注行，兜底契约 ≤300 字口径
        if (full.length() > 300) {
            int keep = 300 - DISCLAIMER.length() - 1;
            full = full.substring(0, keep) + DISCLAIMER;
        }
        return full;
    }
}
