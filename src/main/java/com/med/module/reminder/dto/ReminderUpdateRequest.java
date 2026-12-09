package com.med.module.reminder.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalTime;

/**
 * 提醒设置维护请求（F5-02）。
 */
@Data
public class ReminderUpdateRequest {

    private LocalTime remindTime;

    /** 短信+微信/仅短信/电话外呼 */
    @Size(max = 20, message = "提醒方式取值不合法")
    private String remindType;

    /** 患者本人/授权家属 */
    @Size(max = 20, message = "接收人取值不合法")
    private String receiver;

    @Size(max = 32, message = "家属姓名长度不能超过 32")
    private String receiverName;

    @Size(max = 20, message = "接收手机号长度不能超过 20")
    private String receiverPhone;

    /** 启用/停用 */
    @Size(max = 10, message = "状态取值不合法")
    private String status;
}
