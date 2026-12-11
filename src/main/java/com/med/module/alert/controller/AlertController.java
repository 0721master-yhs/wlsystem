package com.med.module.alert.controller;

import com.med.common.ApiResponse;
import com.med.security.AuditOp;
import com.med.security.RequirePerm;
import com.med.common.PageResult;
import com.med.module.alert.dto.AlertDispatchRequest;
import com.med.module.alert.dto.AlertHandleRequest;
import com.med.module.alert.dto.AlertRuleUpdateRequest;
import com.med.module.alert.service.AlertService;
import com.med.module.alert.vo.AlertDetailVO;
import com.med.module.alert.vo.AlertHandleResultVO;
import com.med.module.alert.vo.AlertItemVO;
import com.med.module.alert.vo.AlertRuleVO;
import com.med.module.alert.vo.AlertStatisticsVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 预警干预（F6-01 ~ F6-05）。
 */
@Tag(name = "预警干预")
@RestController
@RequestMapping("/api/alerts")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @Operation(summary = "预警列表（F6-02）", description = "未闭环优先、紧急优先，附超时标记")
    @GetMapping
        @RequirePerm("alert:view")
    public ApiResponse<PageResult<AlertItemVO>> page(@RequestParam(required = false) String level,
                                                     @RequestParam(required = false) String handleStatus,
                                                     @RequestParam(required = false) Integer page,
                                                     @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(alertService.page(level, handleStatus, page, size));
    }

    @Operation(summary = "预警闭环统计（F6-05）")
    @GetMapping("/statistics")
        @RequirePerm("alert:view")
    public ApiResponse<AlertStatisticsVO> statistics(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String teamName) {
        return ApiResponse.ok(alertService.statistics(from, to, teamName));
    }

    @Operation(summary = "预警规则列表（F6-01）")
    @GetMapping("/rules")
        @RequirePerm("alert:view")
    public ApiResponse<List<AlertRuleVO>> rules(@RequestParam(required = false) Long diseaseId) {
        return ApiResponse.ok(alertService.rules(diseaseId));
    }

    @Operation(summary = "修改预警规则（F6-01）")
    @PutMapping("/rules/{id}")
        @RequirePerm("alert:rule:edit")
    @AuditOp(module = "预警", action = "修改预警规则", bizType = "预警规则")
    public ApiResponse<AlertRuleVO> updateRule(@PathVariable Long id,
                                               @RequestBody AlertRuleUpdateRequest req) {
        return ApiResponse.ok(alertService.updateRule(id, req));
    }

    @Operation(summary = "预警详情（F6-04）")
    @GetMapping("/{id}")
        @RequirePerm("alert:view")
    public ApiResponse<AlertDetailVO> detail(@PathVariable Long id) {
        return ApiResponse.ok(alertService.detail(id));
    }

    @Operation(summary = "处置预警（F6-04）", description = "闭环必须填写处置说明；可顺带生成复诊随访任务")
    @PutMapping("/{id}/handle")
        @RequirePerm("alert:handle")
    @AuditOp(module = "预警", action = "处置预警", bizType = "预警记录")
    public ApiResponse<AlertHandleResultVO> handle(@PathVariable Long id,
                                                   @Valid @RequestBody AlertHandleRequest req) {
        return ApiResponse.ok(alertService.handle(id, req));
    }

    @Operation(summary = "分派预警（F6-03）")
    @PutMapping("/{id}/dispatch")
        @RequirePerm("alert:handle")
    @AuditOp(module = "预警", action = "分派预警", bizType = "预警记录")
    public ApiResponse<Void> dispatch(@PathVariable Long id,
                                      @Valid @RequestBody AlertDispatchRequest req) {
        alertService.dispatch(id, req);
        return ApiResponse.ok();
    }
}
