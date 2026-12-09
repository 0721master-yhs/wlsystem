package com.med.module.edu.controller;

import com.med.common.ApiResponse;
import com.med.module.edu.dto.AiGenerateRequest;
import com.med.module.edu.service.EduAiGenerateService;
import com.med.module.edu.vo.AiApproveVO;
import com.med.module.edu.vo.AiGenerateVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 宣教生成（F7-02）接口，契约 §1。
 *
 * 生成结果一律落 DRAFT 草稿，审核通过后才可推送；
 * approve 走 F7-03 真实推送链路（edu_push_record），返回推送记录 id。
 */
@Tag(name = "健康教育AI宣教生成")
@RestController
@RequestMapping("/api/edu/ai-generate")
public class EduAiGenerateController {

    private final EduAiGenerateService aiGenerateService;

    public EduAiGenerateController(EduAiGenerateService aiGenerateService) {
        this.aiGenerateService = aiGenerateService;
    }

    @Operation(summary = "生成个性化宣教（F7-02）",
            description = "入参 patientId + difficulty（BASIC/ADVANCED）；结果落草稿，每次生成新建记录；"
                    + "content ≤300 字且末尾带智能生成标注行")
    @PostMapping
    public ApiResponse<AiGenerateVO> generate(@Valid @RequestBody AiGenerateRequest req) {
        return ApiResponse.ok(aiGenerateService.generate(req));
    }

    @Operation(summary = "审核通过并推送",
            description = "按患者病种生成已发布资料并走 F7-03 真实推送链路，返回推送记录 id；"
                    + "限医生及以上，重复审核被拦截")
    @PutMapping("/{aiGenId}/approve")
    public ApiResponse<AiApproveVO> approve(@PathVariable Long aiGenId) {
        return ApiResponse.ok(aiGenerateService.approve(aiGenId));
    }
}
