package com.med.module.followup.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 随访规范（F3-01），含病种名称。
 */
@Data
public class SpecVO {

    private Long id;
    private Long diseaseId;
    private String diseaseCode;
    private String diseaseName;
    private String riskLevel;

    /** 随访间隔天数 */
    private Integer freqDays;

    /** 随访方式 */
    private String way;

    /** 必查项目（顿号分隔） */
    private String items;

    private Integer enabled;
    private LocalDateTime updatedAt;

    /** 频次展示文案，如「每 2 月 1 次」 */
    private String freqText;
}
