package com.med.module.edu.vo;

import lombok.Data;

import java.util.List;

/**
 * 推送接收人预览（F7-03）：不落库，仅展示将接收该资料的患者名单。
 */
@Data
public class PushPreviewVO {

    /** 资料 ID */
    private Long materialId;

    /** 资料标题 */
    private String title;

    /** 适用病种 ID */
    private Long diseaseId;

    /** 适用病种名称 */
    private String diseaseName;

    /** 接收人列表（按资料适用病种筛选的在管患者） */
    private List<PushRecipientVO> recipients;
}
