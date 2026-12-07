package com.med.module.patient.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 跨团队调阅授权（F1-05）。
 */
@Data
public class AccessGrantVO {

    private Long id;
    private Long patientId;
    private Long userId;
    private String userName;
    private String purpose;
    private LocalDateTime expireAt;
    private LocalDateTime createdAt;

    /** 是否仍在有效期内（由 service 计算） */
    private Boolean valid;
}
