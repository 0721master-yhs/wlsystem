package com.med.module.edu.vo;

import lombok.Data;

/**
 * AI 生成宣教出参（契约 §1.1）。
 */
@Data
public class AiGenerateVO {

    /** 本次生成记录 id */
    private Long aiGenId;

    /** 患者档案 id */
    private Long patientId;

    /** 阅读难度：BASIC / ADVANCED */
    private String difficulty;

    /** 300 字内短文，末尾固定拼接智能生成标注行 */
    private String content;

    /** 固定 DRAFT（草稿），审核通过后才允许推送 */
    private String status;
}
