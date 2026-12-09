package com.med.module.system.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户管理列表项。不包含密码字段（密码只以哈希形式存在库里，任何接口都不返回）。
 */
@Data
public class SysUserVO {

    private Long id;
    private String username;
    private String realName;

    /** 角色编码：ADMIN / DOCTOR / NURSE / PH */
    private String roleCode;

    /** 角色中文名，便于页面直接展示，避免前端再维护一份映射 */
    private String roleLabel;

    private String teamName;

    /** 1 启用，0 停用 */
    private Integer status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
