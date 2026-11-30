package com.med.module.health;

import com.med.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 健康检查（无需登录），用于确认服务与前端联调是否通。
 */
@Tag(name = "健康检查")
@RestController
public class HealthController {

    @Operation(summary = "服务健康检查")
    @GetMapping("/api/health")
    public ApiResponse<Map<String, Object>> health() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", "UP");
        data.put("app", "med-backend");
        data.put("time", LocalDateTime.now().toString());
        return ApiResponse.ok(data);
    }
}
