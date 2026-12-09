package com.med.module.followup.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 随访执行详情（F4-02/F4-03）：任务与患者信息、上次随访结论、本次需核实项、附件。
 */
@Data
public class TaskExecuteVO {

    private TaskVO task;

    /** 上次随访结论（无历史记录时为 null） */
    private LastRecordVO lastFollowup;

    /** 本次需核实项（按病种给出，可编辑话术提纲的基础） */
    private List<String> checklist;

    /** 已上传附件 */
    private List<AttachmentVO> attachments;

    /** 生成时间（前端免责展示用） */
    private LocalDateTime generatedAt;
}
