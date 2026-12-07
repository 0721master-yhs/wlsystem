package com.med.module.edu.controller;

import com.med.common.ApiResponse;
import com.med.module.edu.dto.EduPushRequest;
import com.med.module.edu.service.EduPushService;
import com.med.module.edu.vo.PushPreviewVO;
import com.med.module.edu.vo.PushResultVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 按病种推送（F7-03）接口。
 *
 * 口径：仅已发布资料可推送；接收人 = 在管患者 ∩ 资料适用病种；
 * 无接收人时返回空列表且不落库；支持家属代收（receiver 由患者端阅读时回填，F7-04）。
 */
@Tag(name = "健康教育按病种推送")
@RestController
@RequestMapping("/api/edu/push")
public class EduPushController {

    private final EduPushService pushService;

    public EduPushController(EduPushService pushService) {
        this.pushService = pushService;
    }

    @Operation(summary = "接收人预览", description = "按资料适用病种筛选在管患者，不落库；供推送确认弹窗展示名单")
    @GetMapping("/recipients")
    public ApiResponse<PushPreviewVO> recipients(@RequestParam Long materialId) {
        return ApiResponse.ok(pushService.preview(materialId));
    }

    @Operation(summary = "执行推送（F7-03）",
            description = "生成推送记录并返回接收人列表；无接收人时返回空列表且不落库（TC-F7-06）")
    @PostMapping
    public ApiResponse<PushResultVO> push(@Valid @RequestBody EduPushRequest req) {
        return ApiResponse.ok(pushService.push(req));
    }

    @Operation(summary = "本月推送人次", description = "统计卡展示用")
    @GetMapping("/month-count")
    public ApiResponse<Long> monthCount() {
        return ApiResponse.ok(pushService.monthCount());
    }
}
