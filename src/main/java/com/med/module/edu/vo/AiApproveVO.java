package com.med.module.edu.vo;

import lombok.Data;

/**
 * 审核通过并推送出参（契约 §1.2）。
 */
@Data
public class AiApproveVO {

    /** 推送记录 id（edu_push_record.id，调 F7-03 推送链路生成） */
    private Long recordId;

    /** 审核通过后生成的资料 id（便于追溯） */
    private Long materialId;
}
