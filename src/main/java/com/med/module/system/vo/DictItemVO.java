package com.med.module.system.vo;

import lombok.Data;

/**
 * 字典项（下拉框 / 管理表格共用）。
 *
 * <p>前端下拉框的 value 取 {@code dictCode}，label 取 {@code dictLabel}；
 * 例如 {@code {dictType:'risk_level', dictCode:'高危', dictLabel:'高危'}}。</p>
 */
@Data
public class DictItemVO {

    private Long id;

    private String dictType;

    private String dictCode;

    private String dictLabel;

    private Integer sortNo;

    /** 1 启用，0 停用；停用项不出现在下拉框，但管理表格里仍可见 */
    private Integer status;

    private String remark;
}
