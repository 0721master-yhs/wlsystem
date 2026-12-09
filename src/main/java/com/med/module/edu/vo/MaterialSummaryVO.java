package com.med.module.edu.vo;

import lombok.Data;

/**
 * 资料库统计（页面顶部统计卡，F7-01）。
 */
@Data
public class MaterialSummaryVO {

    /** 资料总数 */
    private long total;

    /** 图文篇数 */
    private long imageTextCount;

    /** 音频篇数 */
    private long audioCount;

    /** 问答篇数 */
    private long qaCount;

    /** 草稿篇数 */
    private long draftCount;

    /** 待审核篇数 */
    private long pendingReviewCount;

    /** 已发布篇数 */
    private long publishedCount;
}
