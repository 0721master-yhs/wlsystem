package com.med.security;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 角色 → 权限点映射（RBAC 静态授权表）。
 *
 * <p>权限点统一命名为“资源:动作”（如 {@code patient:view}），与前端
 * {@code wlsystem_fronted/src/mock/index.js} 中的 {@code ROLE_PERMS} 一一对应，
 * 前端 {@code v-perm} 指令与 {@code userStore.hasPerm()} 直接消费本表下发的数组。
 *
 * <p>ADMIN 使用通配符 {@code *} 表示全部权限（前端 hasPermission 已支持）。
 *
 * <p>本阶段权限由角色静态推导；后续若改造为“角色—权限”可配置（数据字典或角色表），
 * 只需替换 {@link #of(String)} 的实现，调用方无需改动。
 */
public final class RolePermissions {

    /** 通配符：拥有全部权限。 */
    public static final String ALL = "*";

    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_DOCTOR = "DOCTOR";
    public static final String ROLE_NURSE = "NURSE";
    public static final String ROLE_PH = "PH";

    /** 家庭医生：建档、分层、家属、跨团队授权、计划、任务、指标、用药、预警处置、宣教审核、看板、导入导出。 */
    private static final List<String> DOCTOR = List.of(
            "patient:view", "patient:edit", "patient:layer",
            "patient:import", "patient:export",
            "patient:family:edit", "patient:grant",
            "plan:view", "plan:edit", "plan:generate", "followup:lost:manage",
            "task:view", "task:exec",
            "metric:view", "metric:edit",
            "medication:view", "medication:edit",
            "alert:view", "alert:handle",
            "edu:view", "edu:push", "edu:audit",
            "board:view");

    /** 护士：执行随访、录指标、跟踪用药，不能建档分层、不能处置预警、不能审核宣教。 */
    private static final List<String> NURSE = List.of(
            "patient:view",
            "task:view", "task:exec",
            "metric:view", "metric:edit",
            "medication:view", "medication:edit",
            "alert:view",
            "edu:view", "edu:push",
            "board:view");

    /** 公卫人员：建档与批量导入、家属、规范与预警规则维护、计划生成、失访管理、病种目录、指标录入、宣教。 */
    private static final List<String> PH = List.of(
            "patient:view", "patient:edit", "patient:import", "patient:export",
            "patient:family:edit",
            "plan:generate", "followup:spec:edit", "followup:lost:manage",
            "disease:edit", "alert:rule:edit",
            "task:view",
            "metric:view", "metric:edit",
            "alert:view",
            "edu:view", "edu:push", "edu:material:edit",
            "board:view");

    private static final Map<String, List<String>> BY_ROLE = Map.of(
            ROLE_ADMIN, List.of(ALL),
            ROLE_DOCTOR, DOCTOR,
            ROLE_NURSE, NURSE,
            ROLE_PH, PH);

    private RolePermissions() {
    }

    /**
     * 取角色的权限点列表；角色为空或未知时返回空列表（前端按“无权限”处理）。
     *
     * @param roleCode 数据库 sys_user.role_code，如 ADMIN / DOCTOR / NURSE / PH，大小写不敏感
     */
    public static List<String> of(String roleCode) {
        if (roleCode == null || roleCode.isBlank()) {
            return List.of();
        }
        return BY_ROLE.getOrDefault(roleCode.trim().toUpperCase(Locale.ROOT), List.of());
    }

    /**
     * 判断角色是否拥有某个权限点（ADMIN 恒为 true），供后续接口级校验复用。
     */
    public static boolean has(String roleCode, String permission) {
        if (permission == null || permission.isBlank()) {
            return false;
        }
        List<String> perms = of(roleCode);
        return perms.contains(ALL) || perms.contains(permission.trim());
    }

    /** 全部已定义的角色编码，便于后台“用户与角色”页面下拉使用。 */
    public static List<String> roles() {
        return List.of(ROLE_ADMIN, ROLE_DOCTOR, ROLE_NURSE, ROLE_PH);
    }
}
