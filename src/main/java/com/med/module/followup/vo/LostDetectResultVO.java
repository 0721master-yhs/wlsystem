package com.med.module.followup.vo;

import lombok.Data;

import java.util.List;

/**
 * 失访识别结果（F3-05）。
 */
@Data
public class LostDetectResultVO {

    /** 超期阈值（天） */
    private int days;

    /** 扫描到的超期计划数 */
    private int scanned;

    /** 本次新标记失访的患者数 */
    private int marked;

    /** 跳过数（患者已失访等） */
    private int skipped;

    /** 扫描范围（团队或全部） */
    private String scope;

    /** 明细 */
    private List<LostFollowupVO> items;

    private String message;
}
