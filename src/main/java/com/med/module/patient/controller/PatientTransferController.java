package com.med.module.patient.controller;

import com.med.common.ApiResponse;
import com.med.module.patient.dto.PatientQuery;
import com.med.module.patient.service.PatientTransferService;
import com.med.module.patient.vo.ImportResultVO;
import com.med.security.AuditOp;
import com.med.security.RequirePerm;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

/**
 * 患者批量导入与报表导出（F1-06 导入导出）。
 *
 * <p>单独一个 Controller 是为了不把 PatientController 撑大，路径上仍挂在
 * {@code /api/patients} 下，前端与其他档案接口同一套权限与数据范围。
 */
@Tag(name = "健康档案-导入导出")
@RestController
@RequestMapping("/api/patients")
public class PatientTransferController {

    private final PatientTransferService transferService;

    public PatientTransferController(PatientTransferService transferService) {
        this.transferService = transferService;
    }

    @Operation(summary = "下载批量导入模板", description = "CSV（UTF-8 + BOM），Excel 可直接打开填写")
    @RequirePerm("patient:import")
    @GetMapping("/import-template")
    public ResponseEntity<byte[]> template() {
        return csv(transferService.template(),
                "患者导入模板-" + LocalDate.now() + ".csv");
    }

    @Operation(summary = "批量导入患者档案",
            description = "CSV 文件，单次最多 500 行；逐行校验，任一行不通过则整批不导入并返回错误明细")
    @RequirePerm("patient:import")
    @AuditOp(module = "档案", action = "批量导入", bizType = "患者")
    @PostMapping("/import")
    public ApiResponse<ImportResultVO> importPatients(@RequestParam("file") MultipartFile file) {
        return ApiResponse.ok(transferService.importPatients(file));
    }

    @Operation(summary = "导出档案明细",
            description = "按当前筛选条件导出 CSV，数据范围与列表一致，单次上限 5000 行")
    @RequirePerm("patient:export")
    @AuditOp(module = "档案", action = "导出档案", bizType = "患者")
    @GetMapping("/export")
    public ResponseEntity<byte[]> export(PatientQuery query) {
        return csv(transferService.exportPatients(query),
                "患者档案-" + LocalDate.now() + ".csv");
    }

    @Operation(summary = "导出档案统计报表", description = "按团队 × 风险分层统计在管人数")
    @RequirePerm("patient:export")
    @AuditOp(module = "档案", action = "导出档案统计", bizType = "患者")
    @GetMapping("/export/summary")
    public ResponseEntity<byte[]> exportSummary() {
        return csv(transferService.exportSummary(),
                "档案统计-" + LocalDate.now() + ".csv");
    }

    private ResponseEntity<byte[]> csv(byte[] body, String filename) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "csv", StandardCharsets.UTF_8));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(filename, StandardCharsets.UTF_8).build());
        headers.set(HttpHeaders.CACHE_CONTROL, "no-store");
        return ResponseEntity.ok().headers(headers).body(body);
    }
}
