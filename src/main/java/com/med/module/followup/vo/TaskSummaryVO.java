package com.med.module.followup.vo;

import lombok.Data;

/**
 * 随访任务统计（F4-01）：对应清单页顶部统计卡。
 */
@Data
public class TaskSummaryVO {

    /** 待执行总数 */
    private long pending;
    /** 今日到期 */
    private long todayDue;
    /** 逾期（待执行且计划日期已过） */
    private long overdue;
    /** 本月已完成 */
    private long finishedThisMonth;
    /** 待复核（F4-05 范畴，暂为 0 占位） */
    private long pendingReview;
}
