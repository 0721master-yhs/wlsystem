package com.med.module.ai.controller;

import com.med.common.ApiResponse;
import com.med.security.RequirePerm;
import com.med.module.ai.dto.AiTrendRequest;
import com.med.module.ai.service.AiTrendService;
import com.med.module.ai.vo.AiTrendVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 智能能力入口（F2-05）：当前提供指标趋势解读。
 */
@Tag(name = "智能辅助")
@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiTrendService aiTrendService;

    public AiController(AiTrendService aiTrendService) {
        this.aiTrendService = aiTrendService;
    }

    @Operation(summary = "趋势解读（F2-05）",
            description = "规则解读 + 依据清单；模型未启用时 status=DEGRADED，需医生确认后采纳")
    @PostMapping("/trend-explain")
        @RequirePerm("metric:view")
    public ApiResponse<AiTrendVO> trendExplain(@Valid @RequestBody AiTrendRequest req) {
        return ApiResponse.ok(aiTrendService.explain(req.getPatientId(), req.getDiseaseId()));
    }
}
