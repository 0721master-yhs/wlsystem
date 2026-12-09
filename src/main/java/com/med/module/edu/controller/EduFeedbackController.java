package com.med.module.edu.controller;

import com.med.common.ApiResponse;
import com.med.module.edu.dto.FeedbackQuery;
import com.med.module.edu.dto.ReadReceiptRequest;
import com.med.module.edu.service.EduFeedbackService;
import com.med.module.edu.vo.FavoriteStatsVO;
import com.med.module.edu.vo.FeedbackItemVO;
import com.med.module.edu.vo.ReadReceiptVO;
import com.med.module.edu.vo.UnreadItemVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 健康教育阅读反馈（F7-04）接口。
 *
 * 路径中的 recordId 均指推送记录主键（edu_push_record.id）；
 * push_id 为推送批次号，仅作查询过滤条件。
 */
@Tag(name = "健康教育阅读反馈")
@RestController
@RequestMapping("/api/edu/pushes")
public class EduFeedbackController {

    private final EduFeedbackService feedbackService;

    public EduFeedbackController(EduFeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @Operation(summary = "患者端阅读回执",
            description = "首次回执写入首次阅读时间并置 READ；重复回执不覆盖首次时间，阅读时长累加；家属代收时回填 receiver")
    @PostMapping("/{recordId}/read-receipt")
    public ApiResponse<ReadReceiptVO> readReceipt(@PathVariable Long recordId,
                                                  @Valid @RequestBody ReadReceiptRequest req) {
        return ApiResponse.ok(feedbackService.readReceipt(recordId, req));
    }

    @Operation(summary = "收藏")
    @PostMapping("/{recordId}/favorite")
    public ApiResponse<Boolean> favorite(@PathVariable Long recordId) {
        return ApiResponse.ok(feedbackService.favorite(recordId));
    }

    @Operation(summary = "取消收藏")
    @DeleteMapping("/{recordId}/favorite")
    public ApiResponse<Boolean> unfavorite(@PathVariable Long recordId) {
        return ApiResponse.ok(feedbackService.unfavorite(recordId));
    }

    @Operation(summary = "未读名单查询",
            description = "固定口径 status='UNREAD'，命中 (patient_id, status) 索引；未读患者下次随访任务生成时带提醒标记")
    @GetMapping("/unread")
    public ApiResponse<List<UnreadItemVO>> unread(@RequestParam(required = false) Long patientId,
                                                  @RequestParam(required = false) String pushedBefore) {
        FeedbackQuery q = new FeedbackQuery();
        q.setPatientId(patientId);
        q.setPushedBefore(parseTime(pushedBefore));
        return ApiResponse.ok(feedbackService.unreadList(q));
    }

    @Operation(summary = "推送记录反馈列表",
            description = "推送记录页'阅读状态'列数据源：未读 / 已读+首次阅读时间、阅读时长、是否收藏，可按批次 / 患者过滤")
    @GetMapping("/feedback")
    public ApiResponse<List<FeedbackItemVO>> feedback(@RequestParam(required = false) Long pushId,
                                                      @RequestParam(required = false) Long patientId,
                                                      @RequestParam(required = false) String pushedBefore) {
        FeedbackQuery q = new FeedbackQuery();
        q.setPushId(pushId);
        q.setPatientId(patientId);
        q.setPushedBefore(parseTime(pushedBefore));
        return ApiResponse.ok(feedbackService.feedbackList(q));
    }

    @Operation(summary = "收藏统计", description = "过滤范围内推送记录总数、收藏数与收藏率，可按批次过滤")
    @GetMapping("/favorite-stats")
    public ApiResponse<FavoriteStatsVO> favoriteStats(@RequestParam(required = false) Long pushId) {
        FeedbackQuery q = new FeedbackQuery();
        q.setPushId(pushId);
        return ApiResponse.ok(feedbackService.favoriteStats(q));
    }

    /** 时间参数：yyyy-MM-dd HH:mm:ss，解析失败返回 null（不参与过滤） */
    private java.time.LocalDateTime parseTime(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        return java.time.LocalDateTime.parse(s.trim(),
                java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
}
