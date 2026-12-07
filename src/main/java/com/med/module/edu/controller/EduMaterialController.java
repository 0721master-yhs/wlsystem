package com.med.module.edu.controller;

import com.med.common.ApiResponse;
import com.med.common.PageResult;
import com.med.module.edu.dto.MaterialQuery;
import com.med.module.edu.dto.MaterialSaveRequest;
import com.med.module.edu.service.EduMaterialService;
import com.med.module.edu.vo.MaterialSummaryVO;
import com.med.module.edu.vo.MaterialVO;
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

/**
 * 健康教育资料库（F7-01）接口。
 *
 * 状态流转：草稿 → 待审核 → 已发布，仅允许单向推进；
 * 新建 / 编辑限护士与公卫（ADMIN 全权），审核发布限医生及以上。
 */
@Tag(name = "健康教育资料库")
@RestController
@RequestMapping("/api/edu/materials")
public class EduMaterialController {

    private final EduMaterialService materialService;

    public EduMaterialController(EduMaterialService materialService) {
        this.materialService = materialService;
    }

    @Operation(summary = "分页查询资料",
            description = "支持按标题关键字、适用病种、类型（图文/音频/问答）、状态（草稿/待审核/已发布）筛选")
    @GetMapping
    public ApiResponse<PageResult<MaterialVO>> page(MaterialQuery query) {
        return ApiResponse.ok(materialService.page(query));
    }

    @Operation(summary = "资料库统计", description = "总数、各类型篇数、各状态篇数，对应页面顶部统计卡")
    @GetMapping("/summary")
    public ApiResponse<MaterialSummaryVO> summary() {
        return ApiResponse.ok(materialService.summary());
    }

    @Operation(summary = "资料详情")
    @GetMapping("/{id}")
    public ApiResponse<MaterialVO> detail(@PathVariable Long id) {
        return ApiResponse.ok(materialService.detail(id));
    }

    @Operation(summary = "新建资料（F7-01）",
            description = "初始状态为草稿；限护士、公卫（ADMIN 全权）")
    @PostMapping
    public ApiResponse<MaterialVO> create(@Valid @RequestBody MaterialSaveRequest req) {
        return ApiResponse.ok(materialService.create(req));
    }

    @Operation(summary = "编辑资料", description = "已发布资料不可编辑")
    @PutMapping("/{id}")
    public ApiResponse<MaterialVO> update(@PathVariable Long id,
                                          @Valid @RequestBody MaterialSaveRequest req) {
        return ApiResponse.ok(materialService.update(id, req));
    }

    @Operation(summary = "提交审核", description = "状态流转：草稿 → 待审核")
    @PostMapping("/{id}/submit")
    public ApiResponse<MaterialVO> submit(@PathVariable Long id) {
        return ApiResponse.ok(materialService.submit(id));
    }

    @Operation(summary = "审核发布", description = "状态流转：待审核 → 已发布；限医生及以上")
    @PostMapping("/{id}/publish")
    public ApiResponse<MaterialVO> publish(@PathVariable Long id) {
        return ApiResponse.ok(materialService.publish(id));
    }

    @Operation(summary = "删除资料", description = "已发布资料不可删除")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        materialService.delete(id);
        return ApiResponse.ok();
    }
}
