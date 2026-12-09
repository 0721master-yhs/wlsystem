package com.med.module.medication.controller;

import com.med.common.ApiResponse;
import com.med.common.PageResult;
import com.med.module.medication.dto.MedicationCreateRequest;
import com.med.module.medication.dto.MedicationUpdateRequest;
import com.med.module.medication.service.MedicationService;
import com.med.module.medication.vo.MedicationVO;
import com.med.module.medication.vo.PatientOptionVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import com.med.security.RequirePerm;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 用药管理接口（F5-01 用药登记）。
 */
@Tag(name = "用药管理")
@RestController
@RequestMapping("/api/medications")
public class MedicationController {

    private final MedicationService medicationService;

    public MedicationController(MedicationService medicationService) {
        this.medicationService = medicationService;
    }

    @Operation(summary = "用药记录分页查询（支持患者姓名/档案号、依从性筛选）")
    @RequirePerm("medication:view")
    @GetMapping
    public ApiResponse<PageResult<MedicationVO>> page(
            @RequestParam(required = false) Long patientId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String adherence,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(medicationService.page(patientId, keyword, adherence, page, size));
    }

    @Operation(summary = "用药登记")
    @RequirePerm("medication:edit")
    @PostMapping
    public ApiResponse<MedicationVO> create(@Valid @RequestBody MedicationCreateRequest req) {
        return ApiResponse.ok(medicationService.create(req));
    }

    @Operation(summary = "用药登记信息维护（剂量/频次/结束日期/依从性）")
    @RequirePerm("medication:edit")
    @PutMapping("/{id}")
    public ApiResponse<MedicationVO> update(@PathVariable Long id,
                                            @Valid @RequestBody MedicationUpdateRequest req) {
        return ApiResponse.ok(medicationService.update(id, req));
    }

    @Operation(summary = "在管患者下拉选项（登记用药时选择患者）")
    @RequirePerm("medication:view")
    @GetMapping("/patient-options")
    public ApiResponse<List<PatientOptionVO>> patientOptions(
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(medicationService.patientOptions(keyword));
    }
}
