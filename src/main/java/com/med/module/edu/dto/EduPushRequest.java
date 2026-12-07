package com.med.module.edu.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 推送入参（F7-03）。
 */
@Data
public class EduPushRequest {

    /** 资料 ID，按该资料的适用病种筛选接收人 */
    @NotNull(message = "请选择要推送的资料")
    private Long materialId;
}
