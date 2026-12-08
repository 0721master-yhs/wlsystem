package com.med.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 数据范围判定（F1-06）：角色 → 团队/辖区/本人，以及"不给团队就不能退化成全量"这条红线。
 */
class DataScopesTest {

    private static LoginUser user(String role, String team) {
        return new LoginUser(1L, "u", "用户名", role, team);
    }

    @Test
    void adminAndPhSeeWholeDistrict() {
        assertThat(DataScopes.of("ADMIN")).isEqualTo(DataScope.ALL);
        assertThat(DataScopes.of("PH")).isEqualTo(DataScope.ALL);
        assertThat(DataScopes.of(user("ADMIN", null))).isEqualTo(DataScope.ALL);
        assertThat(DataScopes.of(user("PH", "三团队"))).isEqualTo(DataScope.ALL);
    }

    @Test
    void doctorAndNurseAreLimitedToTheirTeam() {
        assertThat(DataScopes.of("DOCTOR")).isEqualTo(DataScope.TEAM);
        assertThat(DataScopes.of("NURSE")).isEqualTo(DataScope.TEAM);
    }

    @Test
    void unknownRoleGetsNoScopeInsteadOfEverything() {
        assertThat(DataScopes.of((String) null)).isEqualTo(DataScope.NONE);
        assertThat(DataScopes.of("")).isEqualTo(DataScope.NONE);
        assertThat(DataScopes.of("  ")).isEqualTo(DataScope.NONE);
        assertThat(DataScopes.of("PATIENT")).isEqualTo(DataScope.NONE);
        assertThat(DataScopes.of((LoginUser) null)).isEqualTo(DataScope.NONE);
    }

    @Test
    void roleCodeIsCaseInsensitive() {
        assertThat(DataScopes.of("admin")).isEqualTo(DataScope.ALL);
        assertThat(DataScopes.of(" Doctor ")).isEqualTo(DataScope.TEAM);
    }

    @Test
    void teamScopeRequiresATeam() {
        assertThat(DataScopes.teamScopeAvailable(user("DOCTOR", "三团队"))).isTrue();
        // 医生没有团队时必须返回空结果，不能因为没有过滤条件而看到全部
        assertThat(DataScopes.teamScopeAvailable(user("DOCTOR", null))).isFalse();
        assertThat(DataScopes.teamScopeAvailable(user("NURSE", "  "))).isFalse();
        // 全量范围不需要团队
        assertThat(DataScopes.teamScopeAvailable(user("ADMIN", null))).isTrue();
    }
}
