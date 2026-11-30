package com.med.module.auth.vo;

/**
 * 登录用户信息。
 */
public record UserVO(Long id, String username, String name, String role, String team) {
}
