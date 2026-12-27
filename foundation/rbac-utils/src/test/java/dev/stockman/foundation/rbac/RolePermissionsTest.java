package dev.stockman.foundation.rbac;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RolePermissionsTest {

    private static final Map<String, Boolean> MANAGER = Map.of("report.read", true, "report.approve", true, "user.delete", false);
    private static final Map<String, Boolean> ADMIN = Map.of("report.read", true, "report.approve", false, "user.delete", true);

    @Test
    @DisplayName("It should return no permissions when there are no roles")
    void itShouldReturnNoPermissionsWhenThereAreNoRoles() {
        assertThat(RolePermissions.merge(List.of())).isEmpty();
    }

    @Test
    @DisplayName("It should return the permissions of a single role unchanged")
    void itShouldReturnThePermissionsOfASingleRoleUnchanged() {
        assertThat(RolePermissions.merge(List.of(MANAGER))).isEqualTo(MANAGER);
    }

    @Test
    @DisplayName("It should combine permissions that only exist in one role")
    void itShouldCombinePermissionsThatOnlyExistInOneRole() {
        assertThat(RolePermissions.merge(List.of(Map.of("a", true), Map.of("b", true), Map.of("c", false))))
                .isEqualTo(Map.of("a", true, "b", true, "c", false));
    }

    @Test
    @DisplayName("It should grant a permission when any role grants it, in any role order")
    void itShouldGrantAPermissionWhenAnyRoleGrantsItInAnyRoleOrder() {
        Map<String, Boolean> expected = Map.of("report.read", true, "report.approve", true, "user.delete", true);

        assertThat(RolePermissions.merge(List.of(MANAGER, ADMIN))).isEqualTo(expected);
        assertThat(RolePermissions.merge(List.of(ADMIN, MANAGER))).isEqualTo(expected);
    }

    @Test
    @DisplayName("It should keep a grant when only the middle of several roles grants it")
    void itShouldKeepAGrantWhenOnlyTheMiddleOfSeveralRolesGrantsIt() {
        assertThat(RolePermissions.merge(List.of(Map.of("a", false), Map.of("a", true), Map.of("a", false))))
                .isEqualTo(Map.of("a", true));
    }

    @Test
    @DisplayName("It should not grant a permission that every role denies")
    void itShouldNotGrantAPermissionThatEveryRoleDenies() {
        assertThat(RolePermissions.merge(List.of(Map.of("a", false), Map.of("a", false))))
                .isEqualTo(Map.of("a", false));
    }

    @Test
    @DisplayName("It should ignore a role without permissions")
    void itShouldIgnoreARoleWithoutPermissions() {
        assertThat(RolePermissions.merge(List.of(Map.of(), MANAGER))).isEqualTo(MANAGER);
    }

    @Test
    @DisplayName("It should treat a null value as not granted without overriding a grant")
    void itShouldTreatANullValueAsNotGrantedWithoutOverridingAGrant() {
        Map<String, Boolean> unset = Collections.singletonMap("a", null);

        assertThat(RolePermissions.merge(List.of(unset))).isEqualTo(Map.of("a", false));
        assertThat(RolePermissions.merge(List.of(Map.of("a", true), unset))).isEqualTo(Map.of("a", true));
        assertThat(RolePermissions.merge(List.of(unset, Map.of("a", true)))).isEqualTo(Map.of("a", true));
    }

    @Test
    @DisplayName("It should not change the roles and should return an unmodifiable map")
    void itShouldNotChangeTheRolesAndShouldReturnAnUnmodifiableMap() {
        Map<String, Boolean> role = new HashMap<>(Map.of("a", false));

        Map<String, Boolean> effective = RolePermissions.merge(List.of(role, Map.of("a", true)));

        assertThat(role).isEqualTo(Map.of("a", false));
        assertThatThrownBy(() -> effective.put("b", true)).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    @DisplayName("It should reject null roles and permission names")
    void itShouldRejectNullRolesAndPermissionNames() {
        assertThatThrownBy(() -> RolePermissions.merge(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("roles must not be null");
        assertThatThrownBy(() -> RolePermissions.merge(Arrays.asList(MANAGER, null)))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("role must not be null");
        assertThatThrownBy(() -> RolePermissions.merge(List.of(Collections.singletonMap(null, true))))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("permission name must not be null");
    }
}
