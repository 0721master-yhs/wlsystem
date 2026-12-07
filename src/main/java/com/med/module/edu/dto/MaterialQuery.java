package com.med.module.edu.dto;

import lombok.Data;

/**
 * 资料分页查询条件（F7-01）。
 */
@Data
public class MaterialQuery {

    /** 页码，从 1 开始 */
    private Integer page = 1;

    /** 每页条数，最大 100 */
    private Integer size = 10;

    /** 标题关键字，模糊匹配 */
    private String keyword;

    /** 适用病种 disease.id */
    private Long diseaseId;

    /** 类型：图文 / 音频 / 问答 */
    private String materialType;

    /** 状态：草稿 / 待审核 / 已发布 */
    private String publishStatus;

    public int pageSafe() {
        if (page == null || page < 1) {
            return 1;
        }
        return Math.min(page, 1_000_000);
    }

    public int sizeSafe() {
        if (size == null || size < 1) {
            return 10;
        }
        return Math.min(size, 100);
    }

    public int offset() {
        return (pageSafe() - 1) * sizeSafe();
    }
}
