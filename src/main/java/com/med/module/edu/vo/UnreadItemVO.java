package com.med.module.edu.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 未读名单条目（F7-04，口径 status='UNREAD'，命中 (patient_id, status) 索引）。
 */
@Data
public class UnreadItemVO {

    /** 记录主键 */
    private Long recordId;

    /** 推送批次号 */
    private Long pushId;

    /** 患者ID */
    private Long patientId;

    /** 患者姓名 */
    private String patientName;

    /** 资料ID */
    private Long materialId;

    /** 资料标题 */
    private String materialTitle;

    /** 推送时间 */
    private LocalDateTime pushedAt;

    /** 阅读状态：固定 UNREAD */
    private String readStatus;
}
