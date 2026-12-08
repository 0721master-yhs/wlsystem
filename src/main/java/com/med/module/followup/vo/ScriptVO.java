package com.med.module.followup.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 随访话术提纲（F4-04）：规则引擎生成，可编辑，仅作随访辅助。
 */
@Data
public class ScriptVO {

    private Long taskId;
    /** 提纲全文（含上次结论回顾与本次核实项） */
    private String scriptText;
    private LocalDateTime generatedAt;
}
