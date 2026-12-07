package com.med.module.edu.vo;

import lombok.Data;

/**
 * 推送接收人（在管患者，F7-03）。
 */
@Data
public class PushRecipientVO {

    /** 患者 ID */
    private Long patientId;

    /** 档案号 */
    private String patientNo;

    /** 姓名 */
    private String name;
}
