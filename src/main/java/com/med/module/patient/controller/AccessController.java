package com.med.module.patient.controller;

import com.med.common.ApiResponse;
import com.med.module.patient.dto.CreateAccessGrantRequest;
import com.med.module.patient.service.AccessService;
import com.med.module.patient.vo.AccessCheckVO;
import com.med.module.patient.vo.AccessGrantVO;
import com.med.module.patient.vo.AccessLogVO;
import com.med.security.RequirePerm;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 档案调阅与授权（F1-05）。
 */
@Tag(name = "调阅授权")
@RestController
@RequestMapping("/api/patients")
public class AccessController {

    private final AccessService accessService;

    public AccessController(AccessService accessService) {
        this.accessService = accessService;
    }

    @Operation(summary = "检查当前用户能否调阅该档案",
            description = "管理员放行；同团队放行；跨团队需存在未过期授权，否则返回 canAccess=false 与原因")
    @GetMapping("/{id}/access-check")
    public ApiResponse<AccessCheckVO> check(@PathVariable Long id) {
        return ApiResponse.ok(accessService.check(id));
    }

    @Operation(summary = "申请跨团队调阅授权",
            description = "本人登记用途与有效时长（1-72 小时，默认 24）；同团队无需申请")
    @RequirePerm("patient:grant")
    @PostMapping("/{id}/access-grants")
    public ApiResponse<AccessGrantVO> grant(@PathVariable Long id,
                                            @Valid @RequestBody CreateAccessGrantRequest req) {
        return ApiResponse.ok(accessService.grant(id, req));
    }

    @Operation(summary = "授权记录")
    @GetMapping("/{id}/access-grants")
    public ApiResponse<List<AccessGrantVO>> grants(@PathVariable Long id) {
        // 授权/调阅记录属于患者档案内容，先过数据范围（管理员/同团队/有效授权才能看）
        accessService.requireAccess(id);
        return ApiResponse.ok(accessService.listGrants(id));
    }

    @Operation(summary = "调阅记录（最近 50 条）")
    @GetMapping("/{id}/access-logs")
    public ApiResponse<List<AccessLogVO>> logs(@PathVariable Long id) {
        accessService.requireAccess(id);
        return ApiResponse.ok(accessService.logs(id));
    }
}
