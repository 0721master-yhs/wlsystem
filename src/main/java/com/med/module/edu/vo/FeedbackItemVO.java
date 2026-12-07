package com.med.module.edu.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 推送记录阅读反馈条目（F7-04）：推送记录页"阅读状态"列与收藏统计的数据来源。
 */
@Data
public class FeedbackItemVO {

    /** 记录主键 */
    private Long recordId;

    /** 推送批次号 */
    private Long pushId;

    /** 患者ID */
    private Long patientId;

    /** 患者姓名 */
    private String patientName;

    /** 阅读状态：UNREAD / READ */
    private String readStatus;

    /** 首次阅读时间（未读为空） */
    private LocalDateTime firstReadAt;

    /** 累计阅读时长（秒） */
    private Integer readDurationSec;

    /** 是否收藏 */
    private Boolean favorited;
}
