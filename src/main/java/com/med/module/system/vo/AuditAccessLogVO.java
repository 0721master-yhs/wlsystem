package com.med.module.system.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 档案调阅日志（F1-06 与 F1-05 共用数据来源）。
 *
 * <p>比 patient 模块里的 {@code AccessLogVO} 多了两样：患者姓名（页面不用再查一次）、
 * 分页场景下需要的调阅人团队。</p>
 */
@Data
public class AuditAccessLogVO {

    private Long id;
    private Long patientId;
    private String patientName;
    private Long userId;
    private String userName;
    private String roleCode;
    private String teamName;
    private String accessType;
    private String purpose;
    private LocalDateTime createdAt;
}
