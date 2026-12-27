package dev.stockman.foundation.rbac;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Combines the permissions of a user's roles.
 * <p>Permissions are additive: a permission is granted if any role grants it. No role can take away
 * a permission granted by another role, and no role has priority over another.
 */
public final class RolePermissions {

    private RolePermissions() {
    }

    /**
     * Merges the permissions of zero or more roles into one effective set of permissions.
     * <p>A permission is {@code true} if at least one role sets it to {@code true}, otherwise {@code false}.
     * A {@code null} value counts as {@code false}. The order of the roles does not affect the result.
     *
     * @param roles the permissions of each role, keyed by permission name
     * @return an unmodifiable map of every permission named by any role; empty if there are no roles
     * @throws NullPointerException if {@code roles}, any role or any permission name is {@code null}
     */
    public static Map<String, Boolean> merge(Collection<? extends Map<String, Boolean>> roles) {
        Objects.requireNonNull(roles, "roles must not be null");

        Map<String, Boolean> effective = new HashMap<>();
        for (Map<String, Boolean> role : roles) {
            Objects.requireNonNull(role, "role must not be null");
            role.forEach((permission, granted) -> effective.merge(
                    Objects.requireNonNull(permission, "permission name must not be null"),
                    Boolean.TRUE.equals(granted),
                    Boolean::logicalOr));
        }
        return Map.copyOf(effective);
    }
}
