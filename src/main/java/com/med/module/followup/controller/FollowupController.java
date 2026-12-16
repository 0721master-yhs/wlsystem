package com.med.module.followup.controller;

import com.med.common.ApiResponse;
import com.med.common.PageResult;
import com.med.module.followup.dto.RecordReviewRequest;
import com.med.module.followup.dto.TaskCompleteRequest;

import com.med.module.followup.dto.AdjustPlanRequest;
import com.med.module.followup.dto.UpdateSpecRequest;
import com.med.module.followup.service.FollowupExecuteService;
import com.med.module.followup.service.FollowupService;
import com.med.module.followup.service.FollowupTaskService;
import com.med.module.followup.service.FollowupTaskGenerateService;
import com.med.module.followup.service.PlanSuggestionService;
import com.med.module.followup.vo.AttachmentVO;
import com.med.module.followup.vo.FollowupInitiateVO;
import com.med.module.followup.vo.GenerateResultVO;
import com.med.module.followup.vo.LostDetectResultVO;
import com.med.module.followup.vo.LostFollowupVO;
import com.med.module.followup.vo.PlanChangeVO;
import com.med.module.followup.vo.PlanSuggestionVO;
import com.med.module.followup.vo.PlanVO;
import com.med.module.followup.vo.RecordReviewVO;
import com.med.module.followup.vo.SpecVO;
import com.med.module.followup.vo.ScriptVO;
import com.med.module.followup.vo.SummaryDraftVO;
import com.med.module.followup.vo.TaskExecuteVO;
import com.med.module.followup.vo.TaskGenerateResultVO;
import com.med.module.followup.vo.TaskSummaryVO;
import com.med.module.followup.vo.TaskVO;
import com.med.security.AuditOp;
import com.med.security.RequirePerm;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

/**
 * 随访规范（F3-01）、随访计划（F3-02）、任务清单（F4-01）与随访执行（F4-02/F4-03）。
 */
@Tag(name = "随访计划")
@RestController
@RequestMapping("/api/followup")
public class FollowupController {

    private final FollowupService followupService;
    private final FollowupTaskService taskService;
    private final PlanSuggestionService suggestionService;
    private final FollowupTaskGenerateService taskGenerateService;
    private final FollowupExecuteService executeService;

    public FollowupController(FollowupService followupService, FollowupTaskService taskService,
                              FollowupExecuteService executeService,
                              PlanSuggestionService suggestionService,
                              FollowupTaskGenerateService taskGenerateService) {
        this.followupService = followupService;
        this.taskService = taskService;
        this.executeService = executeService;
        this.suggestionService = suggestionService;
        this.taskGenerateService = taskGenerateService;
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
            description = "管理员看全部，其他角色按所属团队过滤；mine=true 只看本人（数据范围第三层，"
                    + "服务端强制执行人=当前用户）；支持日期/状态/仅逾期/分层/方式/执行人/关键字筛选")
    @RequirePerm("task:view")
    @GetMapping("/tasks")
    public ApiResponse<PageResult<TaskVO>> tasks(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Boolean overdue,
            @RequestParam(required = false) String riskLevel,
            @RequestParam(required = false) String way,
            @RequestParam(required = false) Long executorId,
            @RequestParam(required = false) Boolean mine,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(taskService.tasks(
                date, status, overdue, riskLevel, way, executorId, mine, keyword, page, size));
    }

    @Operation(summary = "生成随访任务（按计划到期批量生成，幂等）",
            description = "扫描「执行中」且下次随访日期 <= 今天+days 的计划，为每条计划生成一条「常规随访」任务；"
                    + "同一计划同一天只生成一次；非管理员只处理本团队")
    @RequirePerm("task:exec")
    @PostMapping("/tasks/generate")
    public ApiResponse<TaskGenerateResultVO> generateTasks(@RequestParam(required = false) Integer days) {
        return ApiResponse.ok(taskGenerateService.generate(days));
    }

    @Operation(summary = "为患者发起随访（F1 档案 → F4 任务）",
            description = "取该患者执行中计划中最早到期的一条，生成一条今天的待执行任务；"
                    + "若该计划已有待执行任务则直接返回该任务；医生/护士仅限本团队患者")
    @RequirePerm("task:exec")
    @AuditOp(module = "随访", action = "发起随访", bizType = "患者")
    @PostMapping("/tasks/initiate")
    public ApiResponse<FollowupInitiateVO> initiateFollowup(@RequestParam Long patientId) {
        return ApiResponse.ok(taskGenerateService.initiate(patientId));
    }

    @Operation(summary = "任务统计（F4-01：待执行/今日到期/逾期/本月已完成）",
            description = "mine=true 时只统计本人执行的任务，与任务清单的「只看我的」口径一致")
    @RequirePerm("task:view")
    @GetMapping("/tasks/summary")
    public ApiResponse<TaskSummaryVO> taskSummary(@RequestParam(required = false) Boolean mine) {
        return ApiResponse.ok(taskService.summary(mine));
    }

    @Operation(summary = "随访执行详情（F4-02：上次随访结论 + 本次需核实项 + 附件）")
    @GetMapping("/tasks/{id}/detail")
    public ApiResponse<TaskExecuteVO> taskDetail(@PathVariable Long id) {
        return ApiResponse.ok(executeService.detail(id));
    }

    @Operation(summary = "提交随访记录并完成任务（F4-02 电话随访 / F4-03 门诊与上门）",
            description = "必填：随访方式/内容/依从性（TC-F4-03）；任务已完成时拒绝重复提交（TC-F4-08）")
    @PostMapping("/tasks/{id}/complete")
    public ApiResponse<TaskVO> complete(@PathVariable Long id,
                                        @Valid @RequestBody TaskCompleteRequest req) {
        return ApiResponse.ok(executeService.complete(id, req));
    }

    @Operation(summary = "随访记录复核列表（F4-05：近 30 天记录 + 完整率 + 最新复核状态）")
    @GetMapping("/records/review-list")
    public ApiResponse<List<RecordReviewVO>> reviewList() {
        return ApiResponse.ok(taskService.reviewList());
    }

    @Operation(summary = "复核随访记录（F4-05：通过/退回修改，退回须填意见，TC-F4-06）")
    @PostMapping("/records/{recordId}/review")
    public ApiResponse<RecordReviewVO> review(@PathVariable Long recordId,
                                              @Valid @RequestBody RecordReviewRequest req) {
        return ApiResponse.ok(taskService.review(recordId, req));
    }

    @Operation(summary = "话术提纲生成（F4-04：含上次结论回顾与本次核实项，可编辑）")
    @GetMapping("/tasks/{id}/script")
    public ApiResponse<ScriptVO> script(@PathVariable Long id) {
        return ApiResponse.ok(executeService.script(id));
    }

    @Operation(summary = "摘要草稿生成（F4-04：智能生成仅供参考，不采纳不入档不计考核，TC-F4-05）",
            description = "基于执行表单已填内容生成结构化摘要草稿，仅返回文本；采纳后由前端标注来源随记录入库")
    @PostMapping("/tasks/{id}/summary-draft")
    public ApiResponse<SummaryDraftVO> summaryDraft(@PathVariable Long id,
                                                    @RequestBody TaskCompleteRequest req) {
        return ApiResponse.ok(executeService.draftSummary(id, req));
    }

    @Operation(summary = "上传随访附件（F4-03：单个文件 ≤5MB，TC-F4-07）")
    @PostMapping("/tasks/{id}/attachments")
    public ApiResponse<AttachmentVO> uploadAttachment(@PathVariable Long id,
                                                      @RequestParam("file") MultipartFile file) {
        return ApiResponse.ok(executeService.upload(id, file));
    }

    @Operation(summary = "任务附件列表")
    @GetMapping("/tasks/{id}/attachments")
    public ApiResponse<List<AttachmentVO>> attachments(@PathVariable Long id) {
        return ApiResponse.ok(executeService.attachments(id));
    }

    @Operation(summary = "下载随访附件")
    @GetMapping("/attachments/{attId}/download")
    public ResponseEntity<Resource> download(@PathVariable Long attId) {
        AttachmentVO att = executeService.attachmentsOf(attId);
        Resource resource = executeService.download(attId);
        String encoded = URLEncoder.encode(att.getFileName(), StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encoded)
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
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

    @Operation(summary = "随访计划建议（F3-03）",
            description = "规则版建议引擎：结合风险分层、规范基线、近 30 天指标与预警、依从性、上次随访与失访史，"
                    + "给出建议间隔/方式/日期及依据；仅作参考，不修改计划")
    @GetMapping("/plans/suggestion")
    public ApiResponse<PlanSuggestionVO> suggestion(@RequestParam Long patientId,
                                                    @RequestParam(required = false) Long diseaseId) {
        return ApiResponse.ok(suggestionService.suggest(patientId, diseaseId));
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
