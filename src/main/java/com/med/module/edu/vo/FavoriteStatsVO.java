package com.med.module.edu.vo;

import lombok.Data;

/**
 * 收藏统计（F7-04）：可按推送批次过滤。
 */
@Data
public class FavoriteStatsVO {

    /** 推送记录总条数（过滤范围内） */
    private Long total;

    /** 已收藏条数 */
    private Long favorited;

    /** 收藏率（百分数，保留 1 位小数；total 为 0 时为 0.0） */
    private Double favoritedRate;
}
