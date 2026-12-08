package com.med.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 角色权限点映射的单元测试（F1-06 RBAC）。
 *
 * <p>断言口径与前端 {@code src/mock/index.js} 的 {@code ROLE_PERMS} 一致：
 * 后端下发什么，前端 {@code v-perm} 就按什么显示按钮。
 */
class RolePermissionsTest {

    @Test
    @DisplayName("ADMIN 下发通配符 *")
    void adminGetsWildcard() {
        assertEquals(List.of("*"), RolePermissions.of("ADMIN"));
        assertTrue(RolePermissions.has("ADMIN", "anything:at:all"));
    }

    @Test
    @DisplayName("DOCTOR 拥有建档、分层、预警处置、宣教审核、导入导出")
    void doctorPermissions() {
        List<String> perms = RolePermissions.of("DOCTOR");
        assertTrue(perms.contains("patient:edit"));
        assertTrue(perms.contains("patient:layer"));
        assertTrue(perms.contains("plan:edit"));
        assertTrue(perms.contains("alert:handle"));
        assertTrue(perms.contains("edu:audit"));
        assertTrue(perms.contains("patient:import"));
        assertTrue(perms.contains("patient:export"));
        assertEquals(19, perms.size());
    }

    @Test
    @DisplayName("NURSE 不能建档分层、不能处置预警、不能审核宣教")
    void nursePermissions() {
        assertTrue(RolePermissions.has("NURSE", "metric:edit"));
        assertTrue(RolePermissions.has("NURSE", "task:exec"));
        assertFalse(RolePermissions.has("NURSE", "patient:edit"));
        assertFalse(RolePermissions.has("NURSE", "patient:layer"));
        assertFalse(RolePermissions.has("NURSE", "alert:handle"));
        assertFalse(RolePermissions.has("NURSE", "edu:audit"));
    }

    @Test
    @DisplayName("PH 公卫不参与执行任务与临床处置，但能批量导入与导出")
    void phPermissions() {
        assertTrue(RolePermissions.has("PH", "patient:view"));
        assertTrue(RolePermissions.has("PH", "edu:push"));
        assertTrue(RolePermissions.has("PH", "patient:import"));
        assertTrue(RolePermissions.has("PH", "patient:export"));
        assertFalse(RolePermissions.has("PH", "task:exec"));
        assertFalse(RolePermissions.has("PH", "alert:handle"));
        assertFalse(RolePermissions.has("PH", "patient:layer"));
        assertEquals(10, RolePermissions.of("PH").size());
    }

    @Test
    @DisplayName("角色大小写不敏感，未知角色返回空列表")
    void roleCodeIsCaseInsensitive() {
        assertEquals(RolePermissions.of("DOCTOR"), RolePermissions.of("doctor"));
        assertTrue(RolePermissions.of("nUrSe").contains("task:exec"));
        assertEquals(List.of(), RolePermissions.of(null));
        assertEquals(List.of(), RolePermissions.of("  "));
        assertEquals(List.of(), RolePermissions.of("UNKNOWN"));
        assertFalse(RolePermissions.has(null, "patient:view"));
        assertFalse(RolePermissions.has("DOCTOR", " "));
    }

    @Test
    @DisplayName("字典维护权限只属于管理员")
    void dictPermissionsAreAdminOnly() {
        assertTrue(RolePermissions.has("ADMIN", "dict:view"));
        assertTrue(RolePermissions.has("ADMIN", "dict:edit"));
        assertFalse(RolePermissions.has("DOCTOR", "dict:edit"));
        assertFalse(RolePermissions.has("NURSE", "dict:edit"));
        assertFalse(RolePermissions.has("PH", "dict:view"));
    }

    @Test
    @DisplayName("审计查询与导出只属于管理员")
    void auditPermissionsAreAdminOnly() {
        assertTrue(RolePermissions.has("ADMIN", "audit:view"));
        assertTrue(RolePermissions.has("ADMIN", "audit:export"));
        // 医生、护士、公卫都能看到患者数据，但都不能倒查别人的操作记录
        assertFalse(RolePermissions.has("DOCTOR", "audit:view"));
        assertFalse(RolePermissions.has("NURSE", "audit:view"));
        assertFalse(RolePermissions.has("PH", "audit:view"));
        assertFalse(RolePermissions.has("DOCTOR", "audit:export"));
        assertFalse(RolePermissions.has("PH", "audit:export"));
    }
}
