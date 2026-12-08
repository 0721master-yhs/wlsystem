package com.med.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.med.common.ApiResponse;
import com.med.common.ResultCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;

/**
 * 接口级权限拦截器（F1-06 RBAC）：读取 {@link RequirePerm} 注解，按当前登录用户的角色权限点放行或返回 403。
 *
 * <p>注册在 {@link JwtInterceptor} 之后，因此执行到这里时 {@code UserContext} 已填充。
 * 未标注注解的接口一律放行（登录态仍由 JWT 拦截器保证）。
 */
@Component
public class PermissionInterceptor implements HandlerInterceptor {

    private final ObjectMapper objectMapper;

    public PermissionInterceptor(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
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
            return false;
        }
        for (String perm : required.value()) {
            if (RolePermissions.has(user.role(), perm)) {
                return true;
            }
        }
        writeForbidden(response, "无权限执行该操作，需要权限：" + String.join(" 或 ", required.value())
                + "（当前角色 " + user.role() + "）");
        return false;
    }

    private void writeForbidden(HttpServletResponse response, String message) throws Exception {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(
                ApiResponse.fail(ResultCode.FORBIDDEN.code(), message)));
    }
}
