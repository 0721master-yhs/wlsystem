package com.med.module.system.controller;

import com.med.common.ApiResponse;
import com.med.common.PageResult;
import com.med.module.system.dto.AccessLogQuery;
import com.med.module.system.dto.AuditQuery;
import com.med.module.system.service.AuditService;
import com.med.module.system.vo.AuditAccessLogVO;
import com.med.module.system.vo.AuditLogVO;
import com.med.security.AuditOp;
import com.med.security.RequirePerm;
import com.med.security.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

/**
 * 审计查询与导出（F1-06）。
 *
 * <p>权限：{@code audit:view} 查、{@code audit:export} 导出，当前只有管理员持有
 * （见 {@code RolePermissions}）。<b>注意：能查审计的人也必须被审计</b>——
 * 导出动作本身也会写一条日志，否则"谁把日志导走了"就查不到了。</p>
 */
@Tag(name = "审计日志")
@RestController
@RequestMapping("/api/audit")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @Operation(summary = "操作日志（按人/时间/模块/操作/结果查）")
    @GetMapping("/logs")
    @RequirePerm("audit:view")
    public ApiResponse<PageResult<AuditLogVO>> logs(AuditQuery query) {
        return ApiResponse.ok(auditService.page(query));
    }

    @Operation(summary = "档案调阅日志（按患者/调阅人/时间查）")
    @GetMapping("/access-logs")
    @RequirePerm("audit:view")
    public ApiResponse<PageResult<AuditAccessLogVO>> accessLogs(AccessLogQuery query) {
        return ApiResponse.ok(auditService.accessPage(query));
    }

    @Operation(summary = "导出操作日志（CSV，带导出人水印）")
    @GetMapping("/logs/export")
    @RequirePerm("audit:export")
    @AuditOp(module = "审计", action = "导出操作日志", bizType = "审计日志")
    public ResponseEntity<byte[]> exportLogs(AuditQuery query) {
        String csv = auditService.exportCsv(query, UserContext.get());
        return csvResponse("audit-log-" + LocalDate.now() + ".csv", csv);
    }

    @Operation(summary = "导出档案调阅日志（CSV，带导出人水印）")
    @GetMapping("/access-logs/export")
    @RequirePerm("audit:export")
    @AuditOp(module = "审计", action = "导出调阅日志", bizType = "调阅日志")
    public ResponseEntity<byte[]> exportAccessLogs(AccessLogQuery query) {
        String csv = auditService.exportAccessCsv(query, UserContext.get());
        return csvResponse("access-log-" + LocalDate.now() + ".csv", csv);
    }

    private ResponseEntity<byte[]> csvResponse(String filename, String content) {
        byte[] body = content.getBytes(StandardCharsets.UTF_8);
        // 导出统一带 UTF-8 BOM，Excel 直接打开中文不乱码（与患者导入导出模板一致）
        byte[] out = new byte[com.med.common.CsvUtils.BOM.length + body.length];
        System.arraycopy(com.med.common.CsvUtils.BOM, 0, out, 0, com.med.common.CsvUtils.BOM.length);
        System.arraycopy(body, 0, out, com.med.common.CsvUtils.BOM.length, body.length);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "text/csv;charset=UTF-8")
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(out);
    }
}
