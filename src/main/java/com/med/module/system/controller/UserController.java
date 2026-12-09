package com.med.module.system.controller;

import com.med.common.ApiResponse;
import com.med.common.PageResult;
import com.med.module.system.dto.UserQuery;
import com.med.module.system.dto.UserSaveRequest;
import com.med.module.system.service.SysUserService;
import com.med.module.system.vo.SysUserVO;
import com.med.security.AuditOp;
import com.med.security.LoginUser;
import com.med.security.RequirePerm;
import com.med.security.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户与角色维护（对应原型 admin.html 的「用户与角色」页签）。
 *
 * <p>只有管理员能进：权限点 user:view / user:edit 当前只挂在 ADMIN 的通配 * 上。</p>
 */
@Tag(name = "用户与角色")
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final SysUserService userService;

    public UserController(SysUserService userService) {
        this.userService = userService;
    }

    @Operation(summary = "用户列表", description = "支持按账号/姓名关键字、角色、状态筛选")
    @RequirePerm("user:view")
    @GetMapping
    public ApiResponse<PageResult<SysUserVO>> page(UserQuery query) {
        return ApiResponse.ok(userService.page(query));
    }

    @Operation(summary = "新增用户")
    @RequirePerm("user:edit")
    @AuditOp(module = "用户", action = "新增用户")
    @PostMapping
    public ApiResponse<SysUserVO> create(@Valid @RequestBody UserSaveRequest req) {
        return ApiResponse.ok(userService.create(req));
    }

    @Operation(summary = "修改用户", description = "只能改姓名、角色、团队；账号与密码走各自的口径")
    @RequirePerm("user:edit")
    @AuditOp(module = "用户", action = "修改用户")
    @PutMapping("/{id}")
    public ApiResponse<SysUserVO> update(@PathVariable Long id,
                                         @Valid @RequestBody UserSaveRequest req) {
        LoginUser operator = UserContext.require();
        return ApiResponse.ok(userService.update(id, req, operator));
    }

    @Operation(summary = "启用/停用用户", description = "不能停用当前登录的账号，也不能停用最后一个启用状态的管理员")
    @RequirePerm("user:edit")
    @AuditOp(module = "用户", action = "启停用户")
    @PutMapping("/{id}/status")
    public ApiResponse<SysUserVO> changeStatus(@PathVariable Long id,
                                               @RequestParam("status") Integer status) {
        LoginUser operator = UserContext.require();
        return ApiResponse.ok(userService.changeStatus(id, status, operator));
    }

    @Operation(summary = "重置密码", description = "管理员直接设定新密码，改完请线下告知本人")
    @RequirePerm("user:edit")
    @AuditOp(module = "用户", action = "重置密码")
    @PutMapping("/{id}/password")
    public ApiResponse<Void> resetPassword(@PathVariable Long id,
                                           @RequestBody ResetPasswordRequest req) {
        userService.resetPassword(id, req.password());
        return ApiResponse.ok();
    }

    /** 重置密码请求体。单独定义，避免把密码混进 UserSaveRequest 的校验路径。 */
    public record ResetPasswordRequest(String password) {
    }
}
