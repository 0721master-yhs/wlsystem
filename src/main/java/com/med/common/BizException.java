package com.med.common;

/**
 * 业务异常，统一由 GlobalExceptionHandler 转换为响应体。
 */
public class BizException extends RuntimeException {

    private final int code;

    public BizException(ResultCode rc) {
        super(rc.message());
        this.code = rc.code();
    }

    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }

    public BizException(String message) {
        super(message);
        this.code = ResultCode.BIZ_ERROR.code();
    }

    public int getCode() {
        return code;
    }
}
