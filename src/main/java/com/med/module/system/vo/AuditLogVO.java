package com.med.module.system.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 操作日志（F1-06）。字段与 {@code sys_audit_log} 一致，留给页面直接渲染。
 */
@Data
public class AuditLogVO {

    private Long id;
    private Long userId;
    private String username;
    private String realName;
    private String roleCode;
    private String teamName;
    private String module;
    private String action;
    private String bizType;
    private String bizId;
    private String method;
    private String uri;
    private String queryString;
    private String ip;
    private Integer status;
    private Boolean success;
    private String errorMsg;
    private Integer costMs;
    private LocalDateTime createdAt;
}
