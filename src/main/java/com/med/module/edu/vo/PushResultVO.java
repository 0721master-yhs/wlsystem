package com.med.module.edu.vo;

import lombok.Data;

import java.util.List;

/**
 * 推送结果（F7-03）。无接收人时 pushId 为空、recipients 为空列表，且不产生推送记录。
 */
@Data
public class PushResultVO {

    /** 推送批次号，无接收人时为 null */
    private Long pushId;

    /** 资料 ID */
    private Long materialId;

    /** 资料标题 */
    private String title;

    /** 实际推送人数 */
    private int total;

    /** 接收人列表 */
    private List<PushRecipientVO> recipients;
}
