package com.med.module.system.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新增 / 修改字典项请求。
 *
 * <p>修改时只接受 {@code dictLabel}、{@code sortNo}、{@code status}、{@code remark}；
 * {@code dictType} 与 {@code dictCode} 会被服务端忽略（它们已被业务数据引用，改了会失配）。</p>
 */
@Data
public class DictItemRequest {

    @NotBlank(message = "字典类型不能为空")
    @Pattern(regexp = "^[a-z][a-z0-9_]{1,31}$", message = "字典类型只能是小写字母、数字和下划线，如 risk_level")
    private String dictType;

    @NotBlank(message = "字典取值不能为空")
    @Size(max = 64, message = "字典取值不能超过 64 个字符")
    private String dictCode;

    @NotBlank(message = "显示名称不能为空")
    @Size(max = 64, message = "显示名称不能超过 64 个字符")
    private String dictLabel;

    @Min(value = 0, message = "排序号不能小于 0")
    @Max(value = 9999, message = "排序号不能大于 9999")
    private Integer sortNo;

    @Min(value = 0, message = "状态只能是 0 或 1")
    @Max(value = 1, message = "状态只能是 0 或 1")
    private Integer status;

    @Size(max = 200, message = "备注不能超过 200 个字符")
    private String remark;
}
