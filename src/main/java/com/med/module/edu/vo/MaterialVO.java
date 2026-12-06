package com.med.module.edu.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 资料列表 / 详情返回体（F7-01）。
 */
@Data
public class MaterialVO {

    private Long id;

    /** 标题 */
    private String title;

    /** 适用病种 disease.id */
    private Long diseaseId;

    /** 病种名称，列表展示用 */
    private String diseaseName;

    /** 类型：图文 / 音频 / 问答 */
    private String materialType;

    /** 阅读难度：基础 / 进阶 */
    private String readLevel;

    /** 状态：草稿 / 待审核 / 已发布 */
    private String publishStatus;

    /** 内容 */
    private String content;

    /** 创建人 sys_user.id */
    private Long creatorId;

    /** 创建人姓名 */
    private String creatorName;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
