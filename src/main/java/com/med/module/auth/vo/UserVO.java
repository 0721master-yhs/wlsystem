package com.med.module.auth.vo;

import java.util.List;

/**
 * 登录用户信息。
 *
 * <p>{@code permissions} 为角色对应的权限点列表（如 {@code patient:view}），
 * ADMIN 返回 {@code ["*"]}；前端 {@code stores/user.js} 优先使用后端下发值，
 * 不再回落到 mock 的 {@code ROLE_PERMS}。
 */
public record UserVO(Long id, String username, String name, String role, String team,
                     List<String> permissions) {
}
