package com.med.module.system.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 慢病病种（disease 表）。
 *
 * <p>病种是业务实体而不是普通枚举：它带着「管理类型」「推荐随访次数」「分层依据」，
 * 并且被 {@code patient_disease}、{@code followup_spec}、{@code followup_plan} 按 id 引用，
 * 所以放在独立表里维护，不塞进 {@code sys_dict}。
 */
@Data
public class Disease {

    private Long id;

    /** 病种编码，大写字母开头（HYP、T2DM），建档与报表按它对外标识 */
    private String diseaseCode;

    private String diseaseName;

    /** 管理类型：如「社区管理」「专病管理」 */
    private String manageType;

    /** 推荐年度随访次数文案，如「每季度 1 次」 */
    private String followupFreq;

    /** 分层依据与判定说明（长文本） */
    private String levelRule;

    /** 启用 / 停用 */
    private String status;

    private LocalDateTime createdAt;
}
