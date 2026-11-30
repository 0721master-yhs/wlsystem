package com.med.module.system.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统用户（登录用，非业务表）。
 */
@Data
public class SysUser {

    private Long id;
    private String username;
    private String password;
    private String realName;
    private String roleCode;
    private String teamName;
    private Integer status;
    private LocalDateTime createdAt;
}
