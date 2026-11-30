package com.med.common;

/**
 * 统一业务状态码：0 表示成功，其余为业务错误码。
 */
public enum ResultCode {

    SUCCESS(0, "成功"),
    PARAM_ERROR(40000, "参数校验失败"),
    UNAUTHORIZED(40100, "未登录或登录已过期"),
    FORBIDDEN(40300, "无权访问该资源"),
    NOT_FOUND(40400, "资源不存在"),
    BIZ_ERROR(50000, "业务处理失败"),
    SYSTEM_ERROR(50001, "系统繁忙，请稍后重试");

    private final int code;
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public int code() {
        return code;
    }

    public String message() {
        return message;
    }
}
