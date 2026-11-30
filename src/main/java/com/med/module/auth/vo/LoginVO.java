package com.med.module.auth.vo;

/**
 * 登录返回：token + 过期秒数 + 用户信息。
 */
public record LoginVO(String token, String tokenType, long expiresIn, UserVO user) {
}
