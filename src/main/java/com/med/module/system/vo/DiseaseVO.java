package com.med.module.system.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 病种维护列表项。
 *
 * <p>比实体多两个统计数：{@code patientCount} 说明这个病种被多少份档案登记，
 * {@code specCount} 说明有没有配随访规范 —— 停用前先看这两个数，避免误停。
 */
@Data
public class DiseaseVO {

    private Long id;

    private String diseaseCode;

    private String diseaseName;

    private String manageType;

    private String followupFreq;

    private String levelRule;

    private String status;

    private LocalDateTime createdAt;

    /** 在用档案数（patient_disease 引用数） */
    private Integer patientCount;

    /** 已配置的随访规范条数 */
    private Integer specCount;
}
