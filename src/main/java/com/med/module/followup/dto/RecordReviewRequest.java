package com.med.module.followup.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 随访记录复核请求（F4-05，TC-F4-06）：医生抽查记录后通过或退回。
 */
@Data
public class RecordReviewRequest {

    /** 通过/退回修改 */
    @NotBlank(message = "复核结论不能为空")
    @Size(max = 10, message = "复核结论取值不合法")
    private String reviewStatus;

    /** 复核意见（退回修改时必填） */
    @Size(max = 255, message = "复核意见长度不能超过 255")
    private String reviewNote;
}
