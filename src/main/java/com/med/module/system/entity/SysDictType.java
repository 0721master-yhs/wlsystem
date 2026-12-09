package com.med.module.system.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 数据字典类型（如 risk_level 风险分层）。
 *
 * <p>类型由《数据存储设计说明书》的数据字典章节固定，随初始化脚本写入；
 * 系统不提供“新增类型”的界面入口，避免业务用得上的类型随时冒出来、报表口径失控。</p>
 */
@Data
public class SysDictType {

    /** 类型编码，小写下划线，如 risk_level */
    private String dictType;

    /** 类型名称，如 风险分层 */
    private String typeName;

    private Integer sortNo;

    private String remark;

    private LocalDateTime createdAt;
}
