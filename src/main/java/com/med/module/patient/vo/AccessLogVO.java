package com.med.module.patient.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 档案调阅记录（F1-05）。
 */
@Data
public class AccessLogVO {

    private Long id;
    private Long patientId;
    private Long userId;
    private String userName;
    private String roleCode;
    private String teamName;

    /** 团队内 / 跨团队授权 / 管理员 */
    private String accessType;
    private String purpose;
    private LocalDateTime createdAt;
}
