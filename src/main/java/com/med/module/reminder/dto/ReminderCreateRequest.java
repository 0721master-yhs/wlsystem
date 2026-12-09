package com.med.module.reminder.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalTime;

/**
 * 提醒设置创建请求（F5-02）。
 */
@Data
public class ReminderCreateRequest {

    @NotNull(message = "用药方案不能为空")
    private Long medicationId;

    @NotNull(message = "提醒时间不能为空")
    private LocalTime remindTime;

    /** 短信+微信/仅短信/电话外呼 */
    @NotBlank(message = "提醒方式不能为空")
    @Size(max = 20, message = "提醒方式取值不合法")
    private String remindType;

    /** 患者本人/授权家属 */
    @NotBlank(message = "接收人不能为空")
    @Size(max = 20, message = "接收人取值不合法")
    private String receiver;

    /** 接收人为授权家属时填写 */
    @Size(max = 32, message = "家属姓名长度不能超过 32")
    private String receiverName;

    @Size(max = 20, message = "接收手机号长度不能超过 20")
    private String receiverPhone;
}
