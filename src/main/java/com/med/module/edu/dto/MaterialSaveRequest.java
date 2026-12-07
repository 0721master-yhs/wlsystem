package com.med.module.edu.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 资料新建 / 编辑入参（F7-01）。
 */
@Data
public class MaterialSaveRequest {

    @NotBlank(message = "请输入资料标题")
    @Size(max = 64, message = "标题不能超过 64 个字符")
    private String title;

    @NotNull(message = "请选择适用病种")
    private Long diseaseId;

    /** 类型：图文 / 音频 / 问答 */
    @NotBlank(message = "请选择资料类型")
    private String materialType;

    /** 阅读难度：基础 / 进阶 */
    @NotBlank(message = "请选择阅读难度")
    private String readLevel;

    /** 内容：图文 / 问答为正文，音频为文稿或链接说明 */
    @Size(max = 20000, message = "内容不能超过 20000 个字符")
    private String content;
}
