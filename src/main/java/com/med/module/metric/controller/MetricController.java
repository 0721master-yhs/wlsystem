package com.med.module.metric.controller;

import com.med.common.ApiResponse;
import com.med.security.AuditOp;
import com.med.security.RequirePerm;
import com.med.common.PageResult;
import com.med.module.metric.dto.AbnormalMarkRequest;
import com.med.module.metric.dto.MetricCreateRequest;
import com.med.module.metric.service.MetricService;
import com.med.module.metric.vo.MetricCompareVO;
import com.med.module.metric.vo.MetricItemVO;
import com.med.module.metric.vo.MetricTrendVO;
import com.med.module.metric.vo.RecordResultVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * 指标记录（F2-01 ~ F2-05）。
 */
@Tag(name = "指标记录")
@RestController
@RequestMapping("/api/metrics")
public class MetricController {

    private final MetricService metricService;

    public MetricController(MetricService metricService) {
        this.metricService = metricService;
    }

    @Operation(summary = "录入指标（F2-01）",
            description = "血压需同时传 value（收缩压）与 value2（舒张压）；异常时自动生成预警")
    @PostMapping
        @RequirePerm("metric:edit")
    @AuditOp(module = "指标", action = "录入指标", bizType = "指标记录")
    public ApiResponse<RecordResultVO> create(@Valid @RequestBody MetricCreateRequest req) {
        return ApiResponse.ok(metricService.record(req));
    }

    @Operation(summary = "指标分页列表（F2-02）")
    @GetMapping("/page")
        @RequirePerm("metric:view")
    public ApiResponse<PageResult<MetricItemVO>> page(
            @RequestParam(required = false) Long patientId,
            @RequestParam(required = false) String metricType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(metricService.page(patientId, metricType, from, to, page, size));
    }

    @Operation(summary = "单指标趋势（F2-02）", description = "含数据点、统计、阈值与用药/随访事件")
    @GetMapping("/trend")
        @RequirePerm("metric:view")
    public ApiResponse<MetricTrendVO> trend(@RequestParam Long patientId,
                                            @RequestParam(required = false) String metricType,
                                            @RequestParam(required = false) Integer months) {
        return ApiResponse.ok(metricService.trend(patientId, metricType, months));
    }

    @Operation(summary = "季度达标率对比（F2-04）", description = "团队 vs 辖区，附达标率偏低的重点患者")
    @GetMapping("/compare")
        @RequirePerm("metric:view")
    public ApiResponse<MetricCompareVO> compare(@RequestParam(required = false) Long diseaseId,
                                                @RequestParam(required = false) String quarter) {
        return ApiResponse.ok(metricService.compare(diseaseId, quarter));
    }

    @Operation(summary = "标记 / 取消异常（F2-03）")
    @PostMapping("/{id}/abnormal")
        @RequirePerm("metric:edit")
    @AuditOp(module = "指标", action = "标记异常", bizType = "指标记录")
    public ApiResponse<RecordResultVO> markAbnormal(@PathVariable Long id,
                                                    @Valid @RequestBody AbnormalMarkRequest req) {
        return ApiResponse.ok(metricService.markAbnormal(id, req));
    }
}
