package com.med.module.system.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 数据字典项。
 *
 * <p>业务表里存的是 {@code dictCode} 原值（如 patient.risk_level = '低危'），
 * {@code dictLabel} 只用于界面展示。因此 {@code dictType + dictCode} 一旦被
 * 业务数据引用就不再允许修改，只能停用后新增新值。</p>
 */
@Data
public class SysDict {

    private Long id;

    private String dictType;

    private String dictCode;

    private String dictLabel;

    private Integer sortNo;

    /** 1 启用，0 停用 */
    private Integer status;

    private String remark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
