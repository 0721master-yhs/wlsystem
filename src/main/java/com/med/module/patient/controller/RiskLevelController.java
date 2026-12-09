package com.med.module.patient.controller;

import com.med.common.ApiResponse;
import com.med.module.patient.dto.UpdateRiskLevelRequest;
import com.med.module.patient.service.RiskLevelService;
import com.med.module.patient.vo.RiskLevelLogVO;
import com.med.module.patient.vo.RiskSuggestionVO;
import com.med.security.AuditOp;
import com.med.security.RequirePerm;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 风险分层（F1-03）：系统给建议，医生确认后写入档案并留痕。
 */
@Tag(name = "风险分层")
@RestController
@RequestMapping("/api/patients")
public class RiskLevelController {

    private final RiskLevelService riskLevelService;

    public RiskLevelController(RiskLevelService riskLevelService) {
        this.riskLevelService = riskLevelService;
    }

    @Operation(summary = "获取分层建议",
            description = "按指标 40 + 并发症 30 + 依从性 20 + 年龄病程 10 评分，返回建议分层与各维度依据；不修改数据")
    @GetMapping("/{id}/risk-suggestion")
    public ApiResponse<RiskSuggestionVO> suggestion(@PathVariable Long id) {
        return ApiResponse.ok(riskLevelService.suggest(id));
    }

    @Operation(summary = "确认 / 调整分层",
            description = "医生确认后写入档案并留痕；与系统建议不一致时必须填写原因")
    @RequirePerm("patient:layer")
    @AuditOp(module = "档案", action = "确认分层", bizType = "患者")
    @PostMapping("/{id}/risk-level")
    public ApiResponse<RiskLevelLogVO> confirm(@PathVariable Long id,
                                               @Valid @RequestBody UpdateRiskLevelRequest req) {
        return ApiResponse.ok(riskLevelService.confirm(id, req));
    }

    @Operation(summary = "分层变更历史")
    @GetMapping("/{id}/risk-logs")
    public ApiResponse<List<RiskLevelLogVO>> history(@PathVariable Long id) {
        return ApiResponse.ok(riskLevelService.history(id));
    }
}
