package com.med.module.followup.vo;

import lombok.Data;

/**
 * 计划生成结果统计（F3-02）。
 */
@Data
public class GenerateResultVO {

    /** 计划年度 */
    private String planYear;

    /** 新建数量 */
    private int created;

    /** 更新数量 */
    private int updated;

    /** 因人工调整过而保留、不覆盖的数量 */
    private int adjusted;

    /** 跳过数量（缺规范 / 非在管 等） */
    private int skipped;

    /** 扫描的患者-病种组合数 */
    private int scanned;

    /** 说明 */
    private String message;
}
