package com.med.module.edu.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 阅读回执响应（F7-04）。
 */
@Data
public class ReadReceiptVO {

    /** 记录主键 */
    private Long recordId;

    /** 首次阅读时间（重复回执返回已存值，不覆盖） */
    private LocalDateTime firstReadAt;

    /** 阅读状态：UNREAD / READ */
    private String readStatus;
}
