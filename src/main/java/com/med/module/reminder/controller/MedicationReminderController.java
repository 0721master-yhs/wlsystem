package com.med.module.reminder.controller;

import com.med.common.ApiResponse;
import com.med.common.PageResult;
import com.med.module.reminder.dto.ReminderConfirmRequest;
import com.med.module.reminder.dto.ReminderCreateRequest;
import com.med.module.reminder.dto.ReminderUpdateRequest;
import com.med.module.reminder.service.MedicationReminderService;
import com.med.module.reminder.vo.MedicationReminderVO;
import com.med.module.reminder.vo.FollowupVO;
import com.med.module.reminder.vo.ReminderRecordVO;
import com.med.module.reminder.vo.ReminderSummaryVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import com.med.security.RequirePerm;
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
 * 用药提醒接口（F5-02 用药提醒设置）。
 */
@Tag(name = "用药提醒")
@RestController
@RequestMapping("/api/medication-reminders")
public class MedicationReminderController {

    private final MedicationReminderService reminderService;

    public MedicationReminderController(MedicationReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @Operation(summary = "提醒设置分页查询（支持患者/药品关键字、状态筛选）")
    @RequirePerm("medication:view")
    @GetMapping
    public ApiResponse<PageResult<MedicationReminderVO>> page(
            @RequestParam(required = false) Long patientId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(reminderService.page(patientId, keyword, status, page, size));
    }

    @Operation(summary = "新建提醒设置（提醒时间/方式/接收人）")
    @RequirePerm("medication:edit")
    @PostMapping
    public ApiResponse<MedicationReminderVO> create(@Valid @RequestBody ReminderCreateRequest req) {
        return ApiResponse.ok(reminderService.create(req));
    }

    @Operation(summary = "提醒设置维护（时间/方式/接收人/启停）")
    @RequirePerm("medication:edit")
    @PutMapping("/{id}")
    public ApiResponse<MedicationReminderVO> update(@PathVariable Long id,
                                                    @Valid @RequestBody ReminderUpdateRequest req) {
        return ApiResponse.ok(reminderService.update(id, req));
    }

    @Operation(summary = "模拟发送提醒（生成当日未确认记录，重复发送幂等）")
    @RequirePerm("medication:edit")
    @PostMapping("/{id}/send")
    public ApiResponse<ReminderRecordVO> send(@PathVariable Long id) {
        return ApiResponse.ok(reminderService.send(id));
    }

    @Operation(summary = "发送/确认记录分页查询（默认按提醒日期倒序）")
    @RequirePerm("medication:view")
    @GetMapping("/records")
    public ApiResponse<PageResult<ReminderRecordVO>> records(
            @RequestParam(required = false) Long patientId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String confirmStatus,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(reminderService.recordPage(
                patientId, keyword, confirmStatus, startDate, endDate, page, size));
    }

    @Operation(summary = "确认收到提醒（患者/家属确认，记录反馈时间）")
    @RequirePerm("medication:edit")
    @PostMapping("/records/{id}/confirm")
    public ApiResponse<ReminderRecordVO> confirm(@PathVariable Long id,
                                                 @Valid @RequestBody ReminderConfirmRequest req) {
        return ApiResponse.ok(reminderService.confirm(id, req));
    }

    @Operation(summary = "提醒确认统计（今日概况 + 近 30 天确认率）")
    @RequirePerm("medication:view")
    @GetMapping("/records/summary")
    public ApiResponse<ReminderSummaryVO> summary() {
        return ApiResponse.ok(reminderService.summary());
    }

    @Operation(summary = "漏服跟进名单（F5-05：最近 3 次提醒全部未确认的患者，护士电话核实并调整提醒方式）")
    @RequirePerm("medication:view")
    @GetMapping("/followups")
    public ApiResponse<List<FollowupVO>> followups() {
        return ApiResponse.ok(reminderService.followupList());
    }
}
