package com.med.module.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新建 / 修改用户。
 *
 * <p>新建时 username 与 password 必填；修改时用户名不可变更（登录凭据，改了旧 token 与培训材料全废），
 * 密码走单独的重置接口，不在这里传。</p>
 */
@Data
@Schema(description = "新建/修改用户")
public class UserSaveRequest {

    @Schema(description = "登录账号，字母开头 3~20 位字母数字下划线；修改时忽略")
    @Pattern(regexp = "^[A-Za-z][A-Za-z0-9_]{2,19}$",
            message = "账号需以字母开头，3~20 位字母、数字或下划线")
    private String username;

    @Schema(description = "姓名")
    @NotBlank(message = "姓名不能为空")
    @Size(max = 32, message = "姓名不能超过 32 个字")
    private String realName;

    @Schema(description = "角色：ADMIN / DOCTOR / NURSE / PH")
    @NotBlank(message = "请选择角色")
    private String roleCode;

    @Schema(description = "所属团队，管理员可为空")
    @Size(max = 32, message = "团队名不能超过 32 个字")
    private String teamName;

    @Schema(description = "初始密码，6~32 位；新建时必填，修改时忽略")
    @Size(max = 32, message = "密码不能超过 32 位")
    private String password;
}
