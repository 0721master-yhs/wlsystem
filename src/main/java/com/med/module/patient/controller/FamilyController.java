package com.med.module.patient.controller;

import com.med.common.ApiResponse;
import com.med.module.patient.dto.CreateFamilyRequest;
import com.med.module.patient.dto.UpdateFamilyRequest;
import com.med.module.patient.service.FamilyService;
import com.med.module.patient.vo.PatientFamilyVO;
import com.med.security.RequirePerm;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 家庭成员关联（F1-04）。
 */
@Tag(name = "家庭成员")
@RestController
@RequestMapping("/api/patients")
public class FamilyController {

    private final FamilyService familyService;

    public FamilyController(FamilyService familyService) {
        this.familyService = familyService;
    }

    @Operation(summary = "家属列表")
    @GetMapping("/{id}/families")
    public ApiResponse<List<PatientFamilyVO>> list(@PathVariable Long id) {
        return ApiResponse.ok(familyService.list(id));
    }

    @Operation(summary = "新增家属",
            description = "同一患者最多 10 位；主要照护人需同时授权接收提醒")
    @RequirePerm("patient:family:edit")
    @PostMapping("/{id}/families")
    public ApiResponse<List<PatientFamilyVO>> add(@PathVariable Long id,
                                                  @Valid @RequestBody CreateFamilyRequest req) {
        return ApiResponse.ok(familyService.add(id, req));
    }

    @Operation(summary = "修改家属授权 / 联系方式")
    @RequirePerm("patient:family:edit")
    @PutMapping("/{id}/families/{familyId}")
    public ApiResponse<List<PatientFamilyVO>> update(@PathVariable Long id,
                                                     @PathVariable Long familyId,
                                                     @Valid @RequestBody UpdateFamilyRequest req) {
        return ApiResponse.ok(familyService.update(id, familyId, req));
    }

    @Operation(summary = "删除家属")
    @RequirePerm("patient:family:edit")
    @DeleteMapping("/{id}/families/{familyId}")
    public ApiResponse<List<PatientFamilyVO>> remove(@PathVariable Long id,
                                                     @PathVariable Long familyId) {
        return ApiResponse.ok(familyService.remove(id, familyId));
    }
}
