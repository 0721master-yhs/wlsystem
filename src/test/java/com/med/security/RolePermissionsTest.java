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
    @DisplayName("DOCTOR 拥有建档、分层、家属与授权、计划生成、失访管理、预警处置、宣教审核、导入导出")
    void doctorPermissions() {
        List<String> perms = RolePermissions.of("DOCTOR");
        assertTrue(perms.contains("patient:edit"));
        assertTrue(perms.contains("patient:layer"));
        assertTrue(perms.contains("patient:family:edit"));
        assertTrue(perms.contains("patient:grant"));
        assertTrue(perms.contains("plan:edit"));
        assertTrue(perms.contains("plan:generate"));
        assertTrue(perms.contains("followup:lost:manage"));
        assertTrue(perms.contains("alert:handle"));
        assertTrue(perms.contains("edu:audit"));
        assertTrue(perms.contains("patient:import"));
        assertTrue(perms.contains("patient:export"));
        // 医生不改随访规范、不改病种目录（那是公卫的活）
        assertFalse(perms.contains("followup:spec:edit"));
        assertFalse(perms.contains("disease:edit"));
        assertEquals(23, perms.size());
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
    @DisplayName("PH 公卫能建档、维护规范与病种、生成计划、批量导入导出，但不做临床处置")
    void phPermissions() {
        assertTrue(RolePermissions.has("PH", "patient:view"));
        assertTrue(RolePermissions.has("PH", "patient:edit"));
        assertTrue(RolePermissions.has("PH", "patient:import"));
        assertTrue(RolePermissions.has("PH", "patient:export"));
        assertTrue(RolePermissions.has("PH", "patient:family:edit"));
        assertTrue(RolePermissions.has("PH", "followup:spec:edit"));
        assertTrue(RolePermissions.has("PH", "plan:generate"));
        assertTrue(RolePermissions.has("PH", "followup:lost:manage"));
        assertTrue(RolePermissions.has("PH", "disease:edit"));
        assertTrue(RolePermissions.has("PH", "alert:rule:edit"));
        assertTrue(RolePermissions.has("PH", "edu:push"));
        assertFalse(RolePermissions.has("PH", "task:exec"));
        assertFalse(RolePermissions.has("PH", "alert:handle"));
        assertFalse(RolePermissions.has("PH", "patient:layer"));
        assertFalse(RolePermissions.has("PH", "edu:audit"));
        assertFalse(RolePermissions.has("PH", "dict:edit"));
        assertEquals(18, RolePermissions.of("PH").size());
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
    @DisplayName("用户与角色维护只属于管理员")
    void userPermissionsAreAdminOnly() {
        assertTrue(RolePermissions.has("ADMIN", "user:view"));
        assertTrue(RolePermissions.has("ADMIN", "user:edit"));
        // 谁能登录、谁是什么角色，只有管理员能改；医生/护士/公卫都不行
        assertFalse(RolePermissions.has("DOCTOR", "user:edit"));
        assertFalse(RolePermissions.has("NURSE", "user:edit"));
        assertFalse(RolePermissions.has("PH", "user:view"));
        assertFalse(RolePermissions.has("DOCTOR", "user:view"));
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
