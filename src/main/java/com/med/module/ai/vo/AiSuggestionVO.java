package com.med.module.ai.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 分层建议（需医生确认后生效）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiSuggestionVO {

    private String level;
    private String reason;
}
