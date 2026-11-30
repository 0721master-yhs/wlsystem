package com.med.security;

/**
 * 登录用户上下文（从 JWT 解析而来）。
 */
public record LoginUser(Long id, String username, String name, String role, String team) {
}
