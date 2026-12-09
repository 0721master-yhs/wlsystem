package com.med.module.adherence.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * 服药依从性记录提交请求（F5-03）：随访时录入近一个月情况，服务端按规则计算等级。
 */
@Data
public class AdherenceRecordRequest {

    @NotNull(message = "用药方案不能为空")
    private Long medicationId;

    /** 记录日期（随访日），不传默认当天 */
    private LocalDate recordDate;

    /** 近 30 天漏服次数 */
    @NotNull(message = "漏服次数不能为空")
    @Min(value = 0, message = "漏服次数不能为负数")
    @Max(value = 999, message = "漏服次数不合法")
    private Integer missedCount;

    /** 是否自行停药 */
    @NotNull(message = "是否自行停药不能为空")
    private Boolean stopFlag;

    /** 漏服/停药情况描述 */
    @Size(max = 128, message = "情况描述长度不能超过 128")
    private String missedDetail;
}
