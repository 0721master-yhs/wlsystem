package com.med.module.system.vo;

import lombok.Data;

/**
 * 字典类型（管理页左侧标签用），带条目数统计。
 */
@Data
public class DictTypeVO {

    private String dictType;

    private String typeName;

    private Integer sortNo;

    private String remark;

    /** 该类型下字典项总数（含停用） */
    private Long itemCount;

    /** 该类型下启用项数量（下拉框可选数量） */
    private Long enabledCount;
}
