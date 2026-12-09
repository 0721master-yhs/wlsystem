package com.med.module.adherence.controller;

import com.med.common.ApiResponse;
import com.med.common.PageResult;
import com.med.module.adherence.dto.AdherenceRecordRequest;
import com.med.module.adherence.service.MedicationAdherenceService;
import com.med.module.adherence.vo.AdherenceAnalyzeVO;
import com.med.module.adherence.vo.AdherenceCalcVO;
import com.med.module.adherence.vo.AdherenceRecordVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import com.med.security.RequirePerm;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * 服药依从性接口（F5-03 服药依从性记录）。
 */
@Tag(name = "服药依从性")
@RestController
@RequestMapping("/api/medication-adherences")
public class MedicationAdherenceController {

    private final MedicationAdherenceService adherenceService;

    public MedicationAdherenceController(MedicationAdherenceService adherenceService) {
        this.adherenceService = adherenceService;
    }

    @Operation(summary = "提交随访依从性记录（漏服次数/自行停药，规则计算等级并回写用药登记）")
    @RequirePerm("medication:edit")
    @PostMapping
    public ApiResponse<AdherenceRecordVO> create(@Valid @RequestBody AdherenceRecordRequest req) {
        return ApiResponse.ok(adherenceService.create(req));
    }

    @Operation(summary = "依从性等级计算预览（输入随访情况，返回建议等级与依据）")
    @RequirePerm("medication:view")
    @GetMapping("/calc")
    public ApiResponse<AdherenceCalcVO> calc(
            @RequestParam Long medicationId,
            @RequestParam(required = false) Integer missedCount,
            @RequestParam(required = false) Boolean stopFlag) {
        return ApiResponse.ok(adherenceService.calcPreview(medicationId, missedCount, stopFlag));
    }

    @Operation(summary = "依从性分析（F5-04：结合提醒确认、漏服与随访记录归纳原因，给出沟通建议，智能生成仅供参考）")
    @RequirePerm("medication:view")
    @GetMapping("/analyze")
    public ApiResponse<AdherenceAnalyzeVO> analyze(@RequestParam Long patientId) {
        return ApiResponse.ok(adherenceService.analyze(patientId));
    }

    @Operation(summary = "依从性记录分页查询（患者/等级/日期区间筛选，按记录日期倒序）")
    @RequirePerm("medication:view")
    @GetMapping
    public ApiResponse<PageResult<AdherenceRecordVO>> page(
            @RequestParam(required = false) Long patientId,
            @RequestParam(required = false) Long medicationId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String level,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(adherenceService.page(
                patientId, medicationId, keyword, level, startDate, endDate, page, size));
    }
}
