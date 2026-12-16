package com.med.module.edu.controller;

import com.med.common.ApiResponse;
import com.med.module.edu.service.EduEffectService;
import com.med.module.edu.vo.EduEffectVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 宣教效果评估（F7-05）接口。
 *
 * 口径：入参资料 id，输出推送前后各 3 个月的达标率与差值（TC-F7-05）；
 * 对比区间由前端写入图注；无推送记录的资料返回业务错误提示。
 */
@Tag(name = "健康教育效果评估")
@RestController
@RequestMapping("/api/edu/effect")
public class EduEffectController {

    private final EduEffectService effectService;

    public EduEffectController(EduEffectService effectService) {
        this.effectService = effectService;
    }

    @Operation(summary = "宣教效果评估（F7-05）",
            description = "以最早推送时间为锚点，输出推送前后各 3 个月达标率与差值；"
                    + "达标率取自 health_metric 真实指标数据（口径复用 F2 MetricRules.isControlled），source=REAL")
    @GetMapping
    public ApiResponse<EduEffectVO> effect(@RequestParam Long materialId) {
        return ApiResponse.ok(effectService.evaluate(materialId));
    }
}
