package com.med.module.edu.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 健康教育资料（对应 edu_material 表，F7-01）。
 */
@Data
public class EduMaterial {

    /** 主键 */
    private Long id;

    /** 标题 */
    private String title;

    /** 适用病种 disease.id */
    private Long diseaseId;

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

    /** 创建时间 */
    private LocalDateTime createdAt;
}
