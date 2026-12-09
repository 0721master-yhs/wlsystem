package com.med.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 操作审计标记（F1-06）。
 *
 * <p>只有标了这个注解的接口才会写 {@code sys_audit_log}：审计要的是「谁做了什么」，
 * 不是全量访问日志——全量记会让日志表比业务表还大，且真正要查的操作被噪声埋掉。</p>
 *
 * <p>使用方式：</p>
 * <pre>
 * &#64;AuditOp(module = "档案", action = "新增档案", bizType = "患者")
 * </pre>
 *
 * <p>注意：请求体不会被记录（里面有密码、病情），只记操作人、路径、查询条件、结果与耗时。</p>
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AuditOp {

    /** 模块：档案 / 字典 / 审计 / 认证 */
    String module();

    /** 操作：新增档案 / 修改 / 停用 / 导出 / 登录 */
    String action();

    /** 对象类型，如 患者、字典项；留空表示不区分对象 */
    String bizType() default "";
}
