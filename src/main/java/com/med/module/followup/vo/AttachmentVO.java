package com.med.module.followup.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 随访附件视图对象（F4-03，TC-F4-07）。
 */
@Data
public class AttachmentVO {

    private Long id;
    private Long taskId;
    private String fileName;
    private Long fileSize;
    private LocalDateTime createdAt;
}
