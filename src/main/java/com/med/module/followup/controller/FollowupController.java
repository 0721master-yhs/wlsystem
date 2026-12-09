package com.med.module.followup.controller;

import com.med.common.ApiResponse;
import com.med.common.PageResult;
import com.med.module.followup.dto.AdjustPlanRequest;
import com.med.module.followup.dto.UpdateSpecRequest;
import com.med.module.followup.service.FollowupService;
import com.med.module.followup.service.FollowupTaskService;
import com.med.module.followup.vo.GenerateResultVO;
import com.med.module.followup.vo.LostDetectResultVO;
import com.med.module.followup.vo.LostFollowupVO;
import com.med.module.followup.vo.PlanChangeVO;
import com.med.module.followup.vo.PlanVO;
import com.med.module.followup.vo.SpecVO;
import com.med.module.followup.vo.TaskSummaryVO;
import com.med.module.followup.vo.TaskVO;
import com.med.security.AuditOp;
import com.med.security.RequirePerm;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 随访规范（F3-01）、随访计划（F3-02）与任务清单（F4-01）。
 */
@Tag(name = "随访计划")
@RestController
@RequestMapping("/api/followup")
public class FollowupController {

    private final FollowupService followupService;
    private final FollowupTaskService taskService;

    public FollowupController(FollowupService followupService, FollowupTaskService taskService) {
        this.followupService = followupService;
        this.taskService = taskService;
    }

    @Operation(summary = "随访规范列表（F3-01）", description = "可按病种、分层过滤；返回带频次文案")
    @GetMapping("/specs")
    public ApiResponse<List<SpecVO>> specs(@RequestParam(required = false) Long diseaseId,
                                           @RequestParam(required = false) String riskLevel) {
        return ApiResponse.ok(followupService.specs(diseaseId, riskLevel));
    }

    @Operation(summary = "修改随访规范（F3-01）", description = "调整间隔天数、随访方式、必查项目或启用状态")
    @RequirePerm("followup:spec:edit")
    @AuditOp(module = "随访", action = "修改随访规范")
    @PutMapping("/specs/{id}")
    public ApiResponse<SpecVO> updateSpec(@PathVariable Long id,
                                          @Valid @RequestBody UpdateSpecRequest req) {
        return ApiResponse.ok(followupService.updateSpec(id, req));
    }

    @Operation(summary = "按规范生成年度随访计划（F3-02）",
            description = "按患者分层 + 病种规范计算下次随访日期；同患者+病种+年度幂等更新")
    @RequirePerm("plan:generate")
    @PostMapping("/plans/generate")
    public ApiResponse<GenerateResultVO> generate(@RequestParam(required = false) Integer year,
                                                  @RequestParam(required = false) Long patientId) {
        return ApiResponse.ok(followupService.generate(year, patientId));
    }

    @Operation(summary = "随访计划列表（F3-02）")
    @GetMapping("/plans")
    public ApiResponse<PageResult<PlanVO>> plans(@RequestParam(required = false) String keyword,
                                                 @RequestParam(required = false) String planYear,
                                                 @RequestParam(required = false) String status,
                                                 @RequestParam(required = false) Integer page,
                                                 @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(followupService.plans(keyword, planYear, status, page, size));
    }

    @Operation(summary = "随访任务清单（F4-01：按到期时间升序、风险等级降序，逾期带天数）",
            description = "管理员看全部，其他角色按所属团队过滤；支持日期/状态/仅逾期/分层/方式/执行人/关键字筛选")
    @GetMapping("/tasks")
    public ApiResponse<PageResult<TaskVO>> tasks(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Boolean overdue,
            @RequestParam(required = false) String riskLevel,
            @RequestParam(required = false) String way,
            @RequestParam(required = false) Long executorId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(taskService.tasks(
                date, status, overdue, riskLevel, way, executorId, keyword, page, size));
    }

    @Operation(summary = "任务统计（F4-01：待执行/今日到期/逾期/本月已完成）")
    @GetMapping("/tasks/summary")
    public ApiResponse<TaskSummaryVO> taskSummary() {
        return ApiResponse.ok(taskService.summary());
    }

    @Operation(summary = "调整随访计划（F3-04）", description = "修改下次随访日期/频次/方式，必须填写原因并留痕")
    @PutMapping("/plans/{id}/adjust")
    public ApiResponse<PlanChangeVO> adjust(@PathVariable Long id,
                                            @Valid @RequestBody AdjustPlanRequest req) {
        return ApiResponse.ok(followupService.adjustPlan(id, req));
    }

    @Operation(summary = "计划调整记录（F3-04）")
    @GetMapping("/plans/{id}/changes")
    public ApiResponse<List<PlanChangeVO>> changes(@PathVariable Long id) {
        return ApiResponse.ok(followupService.planChanges(id));
    }

    @Operation(summary = "失访识别（F3-05）",
            description = "扫描超期未随访的计划并标记失访；days 默认 14，可传 patientId 只处理单个患者")
    @RequirePerm("followup:lost:manage")
    @PostMapping("/lost/detect")
    public ApiResponse<LostDetectResultVO> detectLost(@RequestParam(required = false) Integer days,
                                                      @RequestParam(required = false) Long patientId) {
        return ApiResponse.ok(followupService.detectLost(days, patientId));
    }

    @Operation(summary = "失访名单（F3-05）")
    @GetMapping("/lost")
    public ApiResponse<List<LostFollowupVO>> lostList() {
        return ApiResponse.ok(followupService.lostList());
    }

    @Operation(summary = "恢复随访（F3-05）", description = "患者回到在管，相关计划恢复执行中，并记录恢复日志")
    @RequirePerm("followup:lost:manage")
    @PostMapping("/lost/{patientId}/recover")
    public ApiResponse<LostFollowupVO> recover(@PathVariable Long patientId) {
        return ApiResponse.ok(followupService.recoverLost(patientId));
    }
}
