package com.med.module.followup.vo;

import lombok.Data;

/**
 * 随访任务生成结果（F4 与 F3-02 衔接）。
 */
@Data
public class TaskGenerateResultVO {

    /** 扫描到的到期计划数 */
    private int scanned;

    /** 新增任务数 */
    private int created;

    /** 跳过数（已存在同日任务） */
    private int skipped;

    private String message;
}
