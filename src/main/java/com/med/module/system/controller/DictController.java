package com.med.module.system.controller;

import com.med.common.ApiResponse;
import com.med.module.system.dto.DictItemRequest;
import com.med.module.system.service.DictService;
import com.med.module.system.vo.DictItemVO;
import com.med.module.system.vo.DictTypeVO;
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
import java.util.Map;

/**
 * 数据字典（F1-06）接口。
 *
 * <p>读接口 {@code /api/dicts}、{@code /api/dicts/{type}} 对所有登录用户开放——
 * 前端要在建档、计划、预警等页面的下拉框里用它们，不该要求额外权限。</p>
 *
 * <p>{@code /api/dicts/admin/**} 是字典维护视图，权限点为 {@code dict:view}（看）与
 * {@code dict:edit}（改）。当前这两个权限只有 ADMIN 持有（ADMIN 用通配符 {@code *}）；
 * 若以后要让公卫维护字典，在 {@code RolePermissions} 里给 PH 加上 {@code dict:edit} 即可，
 * 本类无需改动。</p>
 */
@Tag(name = "数据字典")
@RestController
@RequestMapping("/api/dicts")
public class DictController {

    private final DictService dictService;

    public DictController(DictService dictService) {
        this.dictService = dictService;
    }

    @Operation(summary = "全部启用字典（按类型分组）",
            description = "前端启动时拉一次并缓存，如 {risk_level:[{dictCode:'高危',dictLabel:'高危'}],...}")
    @GetMapping
    public ApiResponse<Map<String, List<DictItemVO>>> all() {
        return ApiResponse.ok(dictService.allEnabled());
    }

    @Operation(summary = "按类型查询启用字典项", description = "如 /api/dicts/risk_level")
    @GetMapping("/{type}")
    public ApiResponse<List<DictItemVO>> byType(@PathVariable String type) {
        return ApiResponse.ok(dictService.byType(type));
    }

    @Operation(summary = "字典类型列表（含条目数）")
    @RequirePerm("dict:view")
    @GetMapping("/admin/types")
    public ApiResponse<List<DictTypeVO>> types() {
        return ApiResponse.ok(dictService.types());
    }

    @Operation(summary = "字典项列表（管理视图，含停用项）",
            description = "type 为空查全部；status 传 0/1 可只看停用或启用")
    @RequirePerm("dict:view")
    @GetMapping("/admin/items")
    public ApiResponse<List<DictItemVO>> items(@RequestParam(required = false) String type,
                                               @RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) Integer status) {
        return ApiResponse.ok(dictService.adminItems(type, keyword, status));
    }

    @Operation(summary = "新增字典项", description = "类型必须已存在；同类型下取值不能重复")
    @RequirePerm("dict:edit")
    @AuditOp(module = "字典", action = "新增字典项", bizType = "字典项")
    @PostMapping("/admin/items")
    public ApiResponse<DictItemVO> create(@Valid @RequestBody DictItemRequest req) {
        return ApiResponse.ok(dictService.create(req));
    }

    @Operation(summary = "修改字典项", description = "只能改显示名称、排序、状态、备注；类型与取值不可改")
    @RequirePerm("dict:edit")
    @AuditOp(module = "字典", action = "修改字典项", bizType = "字典项")
    @PutMapping("/admin/items/{id}")
    public ApiResponse<DictItemVO> update(@PathVariable Long id, @Valid @RequestBody DictItemRequest req) {
        return ApiResponse.ok(dictService.update(id, req));
    }

    @Operation(summary = "启用 / 停用字典项", description = "status=0 停用、1 启用；停用项不再进下拉框")
    @RequirePerm("dict:edit")
    @AuditOp(module = "字典", action = "启停字典项", bizType = "字典项")
    @PutMapping("/admin/items/{id}/status")
    public ApiResponse<DictItemVO> changeStatus(@PathVariable Long id, @RequestParam Integer status) {
        return ApiResponse.ok(dictService.changeStatus(id, status));
    }
}
