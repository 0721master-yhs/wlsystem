package com.med.module.auth.controller;

import com.med.common.ApiResponse;
import com.med.module.auth.dto.LoginRequest;
import com.med.module.auth.vo.LoginVO;
import com.med.module.auth.vo.UserVO;
import com.med.module.auth.service.AuthService;
import com.med.security.AuditContext;
import com.med.security.AuditOp;
import com.med.security.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口。
 */
@Tag(name = "认证")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "登录")
    @PostMapping("/login")
    @AuditOp(module = "认证", action = "登录", bizType = "系统用户")
    public ApiResponse<LoginVO> login(@Valid @RequestBody LoginRequest req) {
        // 登录时还没有 token，账号先放上下文，审计拦截器负责落库（成功/失败都记）
        AuditContext.setUsername(req.getUsername());
        LoginVO vo = authService.login(req);
        // 登录成功后把操作人完整信息也交给审计，否则这条留痕缺姓名/角色/团队
        UserVO u = vo.user();
        AuditContext.setActor(new AuditContext.Actor(u.id(), u.username(), u.name(), u.role(), u.team()));
        return ApiResponse.ok(vo);
    }

    @Operation(summary = "当前登录用户")
    @GetMapping("/me")
    public ApiResponse<UserVO> me() {
        return ApiResponse.ok(authService.toVO(UserContext.require()));
    }

    @Operation(summary = "退出登录（前端清除 token 即可，此处占位）")
    @PostMapping("/logout")
    public ApiResponse<Void> logout() {
        return ApiResponse.ok();
    }
}
