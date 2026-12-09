package com.med.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.med.common.ApiResponse;
import com.med.common.ResultCode;
import com.med.module.system.entity.SysAuditLog;
import com.med.module.system.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

/**
 * 接口级权限拦截器（F1-06 RBAC）：读取 {@link RequirePerm} 注解，按当前登录用户的角色权限点放行或返回 403。
 *
 * <p>注册在 {@link JwtInterceptor} 之后，因此执行到这里时 {@code UserContext} 已填充。
 * 未标注注解的接口一律放行（登录态仍由 JWT 拦截器保证）。</p>
 *
 * <p>被拒绝的请求也写一条审计：<b>越权尝试本身就是审计要看的证据</b>（TC-S-02）。
 * 这里不依赖 {@link AuditOp} —— 拒绝发生在 preHandle，审计拦截器的 afterCompletion 不会执行。</p>
 */
@Component
public class PermissionInterceptor implements HandlerInterceptor {

    private final ObjectMapper objectMapper;
    private final AuditService auditService;

    public PermissionInterceptor(ObjectMapper objectMapper, AuditService auditService) {
        this.objectMapper = objectMapper;
        this.auditService = auditService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod()) || !(handler instanceof HandlerMethod method)) {
            return true;
        }
        RequirePerm required = method.getMethodAnnotation(RequirePerm.class);
        if (required == null) {
            required = method.getBeanType().getAnnotation(RequirePerm.class);
        }
        if (required == null || required.value().length == 0) {
            return true;
        }
        LoginUser user = UserContext.get();
        if (user == null) {
            writeForbidden(response, "未登录");
            auditDenied(request, null, required.value()[0], "未登录");
            return false;
        }
        for (String perm : required.value()) {
            if (RolePermissions.has(user.role(), perm)) {
                return true;
            }
        }
        String message = "无权限执行该操作，需要权限：" + String.join(" 或 ", required.value())
                + "（当前角色 " + user.role() + "）";
        writeForbidden(response, message);
        auditDenied(request, user, required.value()[0], message);
        return false;
    }

    /**
     * 记一条"越权被拒"审计。写日志失败绝不改变响应结果，所以整段包在 try 里。
     */
    private void auditDenied(HttpServletRequest request, LoginUser user, String permission, String message) {
        try {
            SysAuditLog entry = new SysAuditLog();
            if (user != null) {
                entry.setUserId(user.id());
                entry.setUsername(user.username());
                entry.setRealName(user.name());
                entry.setRoleCode(user.role());
                entry.setTeamName(user.team());
            }
            entry.setModule("权限");
            entry.setAction("越权被拒");
            entry.setBizType(permission);
            entry.setMethod(request.getMethod());
            entry.setUri(request.getRequestURI());
            entry.setIp(maskIp(request.getRemoteAddr()));
            entry.setStatus(HttpServletResponse.SC_FORBIDDEN);
            entry.setSuccess(false);
            entry.setErrorMsg(message);
            entry.setCostMs(0);
            entry.setCreatedAt(LocalDateTime.now());
            auditService.record(entry);
        } catch (Exception ignored) {
            // 审计写失败不影响 403 响应
        }
    }

    /** 与 AuditInterceptor 同一套脱敏规则：IPv4 保留网段、IPv6 只记协议。 */
    private String maskIp(String ip) {
        if (ip == null || ip.isBlank()) {
            return null;
        }
        if (ip.contains(":")) {
            return "IPv6";
        }
        String[] parts = ip.split("\\.");
        return parts.length == 4 ? parts[0] + "." + parts[1] + "." + parts[2] + ".*" : ip;
    }

    private void writeForbidden(HttpServletResponse response, String message) throws Exception {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(
                ApiResponse.fail(ResultCode.FORBIDDEN.code(), message)));
    }
}
