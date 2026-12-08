package com.med.module.patient.vo;

import lombok.Data;

/**
 * 当前用户对某档案的调阅权限检查结果（F1-05）。
 */
@Data
public class AccessCheckVO {

    /** 患者所属团队 */
    private String patientTeam;

    /** 当前用户团队 */
    private String userTeam;

    /** 是否同团队 */
    private Boolean sameTeam;

    /** 是否管理员 */
    private Boolean admin;

    /** 是否存在有效跨团队授权 */
    private Boolean granted;

    /** 能否调阅 */
    private Boolean canAccess;

    /** 说明（不能调阅时给出原因） */
    private String reason;

    /** 授权到期时间（有授权时返回） */
    private String grantExpireAt;

    /** 授权用途（有授权时返回） */
    private String grantPurpose;
}
