package com.med.module.system.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 操作审计日志（F1-06）。对应表 {@code sys_audit_log}。
 */
@Data
public class SysAuditLog {

    private Long id;
    private Long userId;
    private String username;
    private String realName;
    private String roleCode;
    private String teamName;

    /** 档案 / 字典 / 审计 / 认证 / 权限 */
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
