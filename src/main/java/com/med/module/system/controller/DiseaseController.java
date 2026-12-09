package com.med.module.system.controller;

import com.med.common.ApiResponse;
import com.med.module.system.dto.DiseaseSaveRequest;
import com.med.module.system.service.DiseaseService;
import com.med.module.system.vo.DiseaseVO;
import com.med.security.AuditOp;
import com.med.security.RequirePerm;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
 * 病种目录维护（F1-06 数据字典：病种）。
 *
 * <p>与 {@code /api/meta/diseases} 的分工：那里是下拉框用的「启用的病种」，
 * 这里是管理视图（含停用项、含在用档案数），需要 {@code disease:edit}。
 */
@Tag(name = "病种维护", description = "F1-06 数据字典：慢病病种目录的查询、新增、修改与启停")
@RestController
@RequestMapping("/api/diseases")
public class DiseaseController {

    private final DiseaseService diseaseService;

    public DiseaseController(DiseaseService diseaseService) {
        this.diseaseService = diseaseService;
    }

    @Operation(summary = "病种列表", description = "可按编码/名称关键字与状态过滤，带在用档案数与规范条数")
    @RequirePerm("disease:edit")
    @GetMapping
    public ApiResponse<List<DiseaseVO>> list(@RequestParam(required = false) String keyword,
                                             @RequestParam(required = false) String status) {
        return ApiResponse.ok(diseaseService.list(keyword, status));
    }

    @Operation(summary = "新增病种", description = "编码会转成大写；同一编码只能有一个")
    @RequirePerm("disease:edit")
    @AuditOp(module = "字典", action = "新增病种")
    @PostMapping
    public ApiResponse<DiseaseVO> create(@Valid @RequestBody DiseaseSaveRequest request) {
        return ApiResponse.ok(diseaseService.create(request));
    }

    @Operation(summary = "修改病种", description = "只改名称、管理类型、推荐频次与分层依据；编码不可改")
    @RequirePerm("disease:edit")
    @AuditOp(module = "字典", action = "修改病种")
    @PutMapping("/{id}")
    public ApiResponse<DiseaseVO> update(@PathVariable Long id,
                                         @Valid @RequestBody DiseaseSaveRequest request) {
        return ApiResponse.ok(diseaseService.update(id, request));
    }

    @Operation(summary = "启用 / 停用病种", description = "停用只是不再出现在新建档案的下拉里，已建档不受影响")
    @RequirePerm("disease:edit")
    @AuditOp(module = "字典", action = "启停病种")
    @PutMapping("/{id}/status")
    public ApiResponse<DiseaseVO> changeStatus(@PathVariable Long id,
                                               @RequestParam String status) {
        return ApiResponse.ok(diseaseService.changeStatus(id, status));
    }
}
