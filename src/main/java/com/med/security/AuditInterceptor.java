package com.med.security;

import com.med.module.system.entity.SysAuditLog;
import com.med.module.system.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 审计拦截器（F1-06）：只处理标了 {@link AuditOp} 的接口。
 *
 * <p>为什么放在 afterCompletion：这里既能拿到执行耗时，也能拿到最终的 HTTP 状态码，
 * 不用在每个业务方法里手写一遍"记录成功/失败"。</p>
 *
 * <p>拦截器注册顺序是 JWT → 权限 → 审计；afterCompletion 逆序执行，
 * 所以审计跑到这里时 {@link UserContext} 还没被 JWT 拦截器清掉。</p>
 */
@Component
public class AuditInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(AuditInterceptor.class);

    private static final String START_ATTR = "com.med.audit.start";
    /** 由 GlobalExceptionHandler 写入的真实失败原因（业务异常被 @ExceptionHandler 吃掉后这里拿不到 ex）。 */
    private static final String ERROR_ATTR = "com.med.audit.error";

    private static final String[] SENSITIVE_KEYS = {"password", "pwd", "token", "secret", "sign"};

    private final AuditService auditService;

    public AuditInterceptor(AuditService auditService) {
        this.auditService = auditService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (resolve(request, handler) != null) {
            request.setAttribute(START_ATTR, System.currentTimeMillis());
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        AuditOp op = resolve(request, handler);
        if (op == null) {
            return;
        }
        try {
            SysAuditLog entry = new SysAuditLog();
            LoginUser user = UserContext.get();
            if (user != null) {
                entry.setUserId(user.id());
                entry.setUsername(user.username());
                entry.setRealName(user.name());
                entry.setRoleCode(user.role());
                entry.setTeamName(user.team());
            } else {
                // 登录接口没有 token：账号由 AuthController 放进 AuditContext；
                // 登录成功后还带上了姓名/角色/团队，失败时只有 username
                AuditContext.Actor actor = AuditContext.getActor();
                if (actor != null) {
                    entry.setUserId(actor.userId());
                    entry.setUsername(actor.username());
                    entry.setRealName(actor.realName());
                    entry.setRoleCode(actor.roleCode());
                    entry.setTeamName(actor.teamName());
                } else {
                    entry.setUsername(AuditContext.getUsername());
                }
            }
            entry.setModule(op.module());
            entry.setAction(op.action());
            entry.setBizType(op.bizType().isEmpty() ? null : op.bizType());
            entry.setBizId(pathVariable(request));
            entry.setMethod(request.getMethod());
            entry.setUri(request.getRequestURI());
            entry.setQueryString(cleanQuery(request.getQueryString()));
            entry.setIp(maskIp(clientIp(request)));
            entry.setStatus(response.getStatus());
            // 业务异常经 @ExceptionHandler 处理后 HTTP 仍是 200（如「账号或密码错误」），
            // 只按状态码会记成「成功」，所以还要看 GlobalExceptionHandler 留下的错误属性
            entry.setSuccess(response.getStatus() < 400
                    && ex == null
                    && request.getAttribute(ERROR_ATTR) == null);
            entry.setErrorMsg(errorMessage(request, ex));
            entry.setCostMs(costMs(request));
            entry.setCreatedAt(LocalDateTime.now());
            auditService.record(entry);
        } catch (Exception e) {
            log.warn("组装审计日志失败：{}", e.getMessage());
        } finally {
            AuditContext.clear();
        }
    }

    private AuditOp resolve(HttpServletRequest request, Object handler) {
        if (!(handler instanceof HandlerMethod method)) {
            return null;
        }
        // 方法级优先，其次类级
        AuditOp op = method.getMethodAnnotation(AuditOp.class);
        return op != null ? op : method.getBeanType().getAnnotation(AuditOp.class);
    }

    /** 取路径里的 {id}，让"对哪个对象操作"能落到具体一条记录上。 */
    @SuppressWarnings("unchecked")
    private String pathVariable(HttpServletRequest request) {
        Object attr = request.getAttribute("org.springframework.web.servlet.HandlerMapping.uriTemplateVariables");
        if (attr instanceof Map<?, ?> map) {
            Object id = ((Map<String, Object>) map).get("id");
            return id == null ? null : String.valueOf(id);
        }
        return null;
    }

    private int costMs(HttpServletRequest request) {
        Object start = request.getAttribute(START_ATTR);
        if (start instanceof Long s) {
            return (int) Math.min(Integer.MAX_VALUE, System.currentTimeMillis() - s);
        }
        return 0;
    }

    private String errorMessage(HttpServletRequest request, Exception ex) {
        Object handled = request.getAttribute(ERROR_ATTR);
        if (handled != null) {
            return truncate(String.valueOf(handled), 400);
        }
        if (ex == null) {
            return null;
        }
        Throwable root = ex;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        return truncate(root.getClass().getSimpleName() + ": " + root.getMessage(), 400);
    }

    /**
     * 查询条件落库前剔掉敏感字段：密码、token 这类东西不能因为"顺手记个 URL"进日志。
     */
    private String cleanQuery(String query) {
        if (query == null || query.isEmpty()) {
            return null;
        }
        StringBuilder kept = new StringBuilder();
        for (String pair : query.split("&")) {
            int idx = pair.indexOf('=');
            String key = (idx < 0 ? pair : pair.substring(0, idx)).toLowerCase();
            boolean sensitive = false;
            for (String s : SENSITIVE_KEYS) {
                if (key.contains(s)) {
                    sensitive = true;
                    break;
                }
            }
            if (sensitive) {
                continue;
            }
            if (kept.length() > 0) {
                kept.append('&');
            }
            kept.append(pair);
        }
        return kept.length() == 0 ? null : truncate(kept.toString(), 500);
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            return comma > 0 ? forwarded.substring(0, comma).trim() : forwarded.trim();
        }
        return request.getRemoteAddr();
    }

    /** 需求规约要求日志脱敏：IPv4 只保留网段，IPv6 只保留协议类型。 */
    private String maskIp(String ip) {
        if (ip == null || ip.isBlank()) {
            return null;
        }
        if (ip.contains(":")) {
            return "IPv6";
        }
        String[] parts = ip.split("\\.");
        if (parts.length == 4) {
            return parts[0] + "." + parts[1] + "." + parts[2] + ".*";
        }
        return ip;
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max - 1) + "…";
    }
}
