package com.med.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 接口级权限校验（F1-06 RBAC）。
 *
 * <p>标在 Controller 方法或类上，由 {@link PermissionInterceptor} 在进入方法前校验；
 * 当前登录用户的角色权限点来自 {@link RolePermissions}（与前端 v-perm 同一套编码）。
 *
 * <pre>{@code
 * @RequirePerm("patient:edit")                       // 单一权限
 * @RequirePerm({"alert:handle", "alert:view"})       // 满足其一即可
 * }</pre>
 *
 * <p>校验失败返回 HTTP 403 + {@code {"code":40300,...}}，可供 TC-S-02 断言。
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequirePerm {

    /** 需要的权限点；多个时满足任意一个即可通过。 */
    String[] value();
}
