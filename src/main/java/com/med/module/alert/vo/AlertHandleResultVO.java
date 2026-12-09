package com.med.module.alert.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 预警处置结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AlertHandleResultVO {

    private Long alertId;
    private String handleStatus;
    private LocalDateTime closedAt;
}
