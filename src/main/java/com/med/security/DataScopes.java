package com.med.security;

import java.util.Locale;

/**
 * 角色 → 数据范围映射（F1-06 授权模型的第二层：组织范围）。
 *
 * <p>口径来源：任务卡「RBAC 与数据范围：团队/辖区/本人」与需求规约「角色—组织—数据范围三层授权」。
 *
 * <ul>
 *   <li>ADMIN 系统管理员：{@link DataScope#ALL} 全院</li>
 *   <li>PH 公卫人员：{@link DataScope#ALL} 辖区（负责建档、规范维护、团队统计）</li>
 *   <li>DOCTOR 家庭医生：{@link DataScope#TEAM} 本团队（跨团队需 F1-05 授权）</li>
 *   <li>NURSE 护士：{@link DataScope#TEAM} 本团队（随访任务按团队分派）</li>
 * </ul>
 *
 * <p>未知角色返回 {@link DataScope#NONE}：查询侧必须返回空结果，禁止在没有过滤条件时退化为全量。
 */
public final class DataScopes {

    private DataScopes() {
    }

    /** 按角色编码判定数据范围（大小写不敏感；null / 空串 / 未知角色 → NONE）。 */
    public static DataScope of(String roleCode) {
        if (roleCode == null || roleCode.isBlank()) {
            return DataScope.NONE;
        }
        return switch (roleCode.trim().toUpperCase(Locale.ROOT)) {
            case RolePermissions.ROLE_ADMIN, RolePermissions.ROLE_PH -> DataScope.ALL;
            case RolePermissions.ROLE_DOCTOR, RolePermissions.ROLE_NURSE -> DataScope.TEAM;
            default -> DataScope.NONE;
        };
    }

    /** 按当前登录用户判定数据范围。 */
    public static DataScope of(LoginUser user) {
        return user == null ? DataScope.NONE : of(user.role());
    }

    /**
     * 团队范围是否可用：范围是 TEAM 时必须有团队名，否则宁可返回空数据也不能放开成全量。
     */
    public static boolean teamScopeAvailable(LoginUser user) {
        return of(user) != DataScope.TEAM || (user.team() != null && !user.team().isBlank());
    }
}
