package com.med.module.reminder.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 提醒确认请求（F5-02）：患者或家属确认收到提醒。
 */
@Data
public class ReminderConfirmRequest {

    /** 患者本人/授权家属 */
    @NotBlank(message = "确认人不能为空")
    @Size(max = 20, message = "确认人取值不合法")
    private String confirmBy;
}
