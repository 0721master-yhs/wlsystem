package com.med.module.patient.controller;

import com.med.common.ApiResponse;
import com.med.common.PageResult;
import com.med.module.patient.dto.AddPatientDiseaseRequest;
import com.med.module.patient.dto.CreatePatientRequest;
import com.med.module.patient.dto.PatientQuery;
import com.med.module.patient.service.PatientService;
import com.med.module.patient.vo.PatientDiseaseVO;
import com.med.module.patient.vo.PatientVO;
import com.med.security.LoginUser;
import com.med.security.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 健康档案（F1）接口。
 */
@Tag(name = "健康档案")
@RestController
@RequestMapping("/api/patients")
public class PatientController {

    private final PatientService patientService;

    public PatientController(PatientService patientService) {
        this.patientService = patientService;
    }

    @Operation(summary = "分页查询患者档案",
            description = "支持按姓名/档案号关键字、风险分层、状态、签约医生筛选；page 从 1 开始，size 最大 100")
    @GetMapping
    public ApiResponse<PageResult<PatientVO>> page(PatientQuery query) {
        // 非管理员只能看到本团队的档案（F1-05 数据范围）；管理员可看全部
        LoginUser user = UserContext.require();
        if (!"ADMIN".equalsIgnoreCase(user.role())) {
            query.setTeamName(user.team());
        }
        return ApiResponse.ok(patientService.page(query));
    }

    @Operation(summary = "查询档案详情")
    @GetMapping("/{id}")
    public ApiResponse<PatientVO> detail(@PathVariable Long id) {
        return ApiResponse.ok(patientService.detail(id));
    }

    @Operation(summary = "新建患者档案（F1-01）",
            description = "档案号由系统按 PT-年份-序号 生成；可同时登记多个病种（diseaseIds）")
    @PostMapping
    public ApiResponse<PatientVO> create(@Valid @RequestBody CreatePatientRequest req) {
        return ApiResponse.ok(patientService.create(req));
    }

    @Operation(summary = "查询患者已登记病种（F1-02）")
    @GetMapping("/{id}/diseases")
    public ApiResponse<List<PatientDiseaseVO>> diseases(@PathVariable Long id) {
        return ApiResponse.ok(patientService.diseases(id));
    }

    @Operation(summary = "登记病种（F1-02）", description = "同一病种重复登记会被拦截；返回登记后的完整病种列表")
    @PostMapping("/{id}/diseases")
    public ApiResponse<List<PatientDiseaseVO>> addDisease(@PathVariable Long id,
                                                          @Valid @RequestBody AddPatientDiseaseRequest req) {
        return ApiResponse.ok(patientService.addDisease(id, req));
    }

    @Operation(summary = "取消病种登记（F1-02）")
    @DeleteMapping("/{id}/diseases/{diseaseId}")
    public ApiResponse<List<PatientDiseaseVO>> removeDisease(@PathVariable Long id,
                                                             @PathVariable Long diseaseId) {
        return ApiResponse.ok(patientService.removeDisease(id, diseaseId));
    }
}
