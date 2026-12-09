package com.med.module.followup.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 随访摘要草稿（F4-04）：智能生成仅供参考；
 * 未经护士采纳不入档、不计考核（TC-F4-05），采纳后由前端标注来源随记录入库。
 */
@Data
public class SummaryDraftVO {

    private Long taskId;
    /** 摘要草稿全文 */
    private String draftText;
    private LocalDateTime generatedAt;
}
