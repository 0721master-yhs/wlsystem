package com.med.common;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.stream.Collectors;

/**
 * 全局异常处理：业务异常返回 200 + 业务码，参数错误返回 400，其余返回 500。
 *
 * <p>认证类业务码对齐 HTTP 状态，方便前端与测试用例直接按状态断言：
 * 40100 → 401 未登录，40300 → 403 越权（TC-S-01 / TC-S-02）。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BizException.class)
    public ResponseEntity<ApiResponse<Void>> handleBiz(BizException ex, HttpServletRequest request) {
        // 留给审计拦截器：业务异常被 @ExceptionHandler 吃掉后，afterCompletion 拿不到原始异常
        request.setAttribute("com.med.audit.error", ex.getMessage());
        ApiResponse<Void> body = ApiResponse.fail(ex.getCode(), ex.getMessage());
        HttpStatus status = switch (ex.getCode()) {
            case 40100 -> HttpStatus.UNAUTHORIZED;
            case 40300 -> HttpStatus.FORBIDDEN;
            default -> HttpStatus.OK;
        };
        return ResponseEntity.status(status).body(body);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleInvalid(MethodArgumentNotValidException ex, HttpServletRequest request) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("；"));
        request.setAttribute("com.med.audit.error", message);
        return ApiResponse.fail(ResultCode.PARAM_ERROR.code(), message);
    }

    /**
     * 请求体解析不出来（字段类型不对、JSON 语法错）按参数错误返回 400，
     * 不要落到 500「系统繁忙」——前端与测试用例要能区分「填错了」和「服务挂了」。
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleUnreadable(HttpMessageNotReadableException ex, HttpServletRequest request) {
        String message = "请求体格式不正确：请检查字段类型（数字字段不要传 true/false，日期用 yyyy-MM-dd）";
        request.setAttribute("com.med.audit.error", message);
        return ApiResponse.fail(ResultCode.PARAM_ERROR.code(), message);
    }

    /** 路径/查询参数类型不对，例如 /api/patients/abc 里的 abc。 */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        String message = "参数「" + ex.getName() + "」取值不合法：" + ex.getValue();
        request.setAttribute("com.med.audit.error", message);
        return ApiResponse.fail(ResultCode.PARAM_ERROR.code(), message);
    }

    /**
     * 缺少必填的查询参数，例如 PUT /api/users/{id}/status 没带 ?status=0。
     * 按参数错误返回 400，避免落到 500「系统繁忙」让调用方误以为服务挂了。
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleMissingParam(MissingServletRequestParameterException ex,
                                                HttpServletRequest request) {
        String message = "缺少必填参数「" + ex.getParameterName() + "」";
        request.setAttribute("com.med.audit.error", message);
        return ApiResponse.fail(ResultCode.PARAM_ERROR.code(), message);
    }

    /** 访问了不存在的路径/接口：返回 404，不记为 500 系统错误。 */
    @ExceptionHandler(NoResourceFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiResponse<Void> handleNoResource(NoResourceFoundException ex, HttpServletRequest request) {
        String path = request.getRequestURI();
        log.info("请求路径不存在 uri={}", path);
        request.setAttribute("com.med.audit.error", "请求的路径不存在：" + path);
        return ApiResponse.fail(ResultCode.NOT_FOUND.code(),
                "请求的路径不存在：" + path + "（后端只提供 /api 接口，请访问前端页面 http://localhost:5173）");
    }

    /** 路径存在、请求方法不对（如 DELETE /api/users）：405，不要落到 500。 */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    @ResponseStatus(HttpStatus.METHOD_NOT_ALLOWED)
    public ApiResponse<Void> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex,
                                                      HttpServletRequest request) {
        String message = "接口 " + request.getRequestURI() + " 不支持 " + ex.getMethod() + " 请求";
        request.setAttribute("com.med.audit.error", message);
        return ApiResponse.fail(ResultCode.PARAM_ERROR.code(), message);
    }

    /** Content-Type 不是接口要的 JSON / multipart：415，不要落到 500。 */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    @ResponseStatus(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
    public ApiResponse<Void> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex,
                                                         HttpServletRequest request) {
        String message = "请求体类型不支持：" + ex.getContentType();
        request.setAttribute("com.med.audit.error", message);
        return ApiResponse.fail(ResultCode.PARAM_ERROR.code(), message);
    }

    /** multipart 请求里缺了必填文件（如导入没带 file）：400，不要落到 500。 */
    @ExceptionHandler(MissingServletRequestPartException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleMissingPart(MissingServletRequestPartException ex, HttpServletRequest request) {
        String message = "缺少必填的文件/表单项「" + ex.getRequestPartName() + "」";
        request.setAttribute("com.med.audit.error", message);
        return ApiResponse.fail(ResultCode.PARAM_ERROR.code(), message);
    }

    /** 不是 multipart 请求却调了上传接口（或上传内容损坏）：400。 */
    @ExceptionHandler(MultipartException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleMultipart(MultipartException ex, HttpServletRequest request) {
        String message = "上传请求格式不正确：请用 multipart/form-data 上传文件";
        request.setAttribute("com.med.audit.error", message);
        return ApiResponse.fail(ResultCode.PARAM_ERROR.code(), message);
    }

    /** 上传文件超过大小限制：413。 */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
    public ApiResponse<Void> handleUploadTooLarge(MaxUploadSizeExceededException ex, HttpServletRequest request) {
        String message = "上传文件过大，请缩小后重试";
        request.setAttribute("com.med.audit.error", message);
        return ApiResponse.fail(ResultCode.PARAM_ERROR.code(), message);
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ApiResponse<Void> handleOther(Exception ex, HttpServletRequest request) {
        log.error("未处理异常 uri={}", request.getRequestURI(), ex);
        return ApiResponse.fail(ResultCode.SYSTEM_ERROR);
    }
}
