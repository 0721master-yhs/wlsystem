package com.med.module.system.controller;

import com.med.common.ApiResponse;
import com.med.module.system.mapper.MetaMapper;
import com.med.module.system.vo.DiseaseOption;
import com.med.module.system.vo.DoctorOption;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 基础数据接口（下拉字典）：医生、病种。
 */
@Tag(name = "基础数据")
@RestController
@RequestMapping("/api/meta")
public class MetaController {

    private final MetaMapper metaMapper;

    public MetaController(MetaMapper metaMapper) {
        this.metaMapper = metaMapper;
    }

    @Operation(summary = "在岗医生列表")
    @GetMapping("/doctors")
    public ApiResponse<List<DoctorOption>> doctors() {
        return ApiResponse.ok(metaMapper.selectDoctors());
    }

    @Operation(summary = "启用病种列表")
    @GetMapping("/diseases")
    public ApiResponse<List<DiseaseOption>> diseases() {
        return ApiResponse.ok(metaMapper.selectDiseases());
    }
}
