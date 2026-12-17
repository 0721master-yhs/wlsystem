package com.med.module.system.controller;

import com.med.common.ApiResponse;
import com.med.module.system.mapper.MetaMapper;
import com.med.module.system.vo.DiseaseOption;
import com.med.module.system.vo.DoctorOption;
import com.med.security.DataScope;
import com.med.security.DataScopes;
import com.med.security.LoginUser;
import com.med.security.UserContext;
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

    @Operation(summary = "在岗医生列表（按数据范围过滤：团队用户只返回本团队）")
    @GetMapping("/doctors")
    public ApiResponse<List<DoctorOption>> doctors() {
        LoginUser user = UserContext.require();
        DataScope scope = DataScopes.of(user);
        if (scope == DataScope.TEAM) {
            if (!DataScopes.teamScopeAvailable(user)) {
                return ApiResponse.ok(List.of());
            }
            return ApiResponse.ok(metaMapper.selectDoctorsByTeam(user.team()));
        }
        if (scope == DataScope.NONE) {
            return ApiResponse.ok(List.of());
        }
        return ApiResponse.ok(metaMapper.selectDoctors());
    }

    @Operation(summary = "启用病种列表")
    @GetMapping("/diseases")
    public ApiResponse<List<DiseaseOption>> diseases() {
        return ApiResponse.ok(metaMapper.selectDiseases());
    }
}
