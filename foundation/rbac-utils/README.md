# Foundation RBAC Utils

Combines the permissions of a user's roles into one effective set. It has no dependencies outside the JDK.

## Usage

Each role is a map of permission names to whether the role grants them:

```java
import dev.stockman.foundation.rbac.RolePermissions;

Map<String, Boolean> manager = Map.of("report.approve", true, "user.delete", false);
Map<String, Boolean> admin = Map.of("report.approve", false, "user.delete", true);

Map<String, Boolean> effective = RolePermissions.merge(List.of(manager, admin));
// report.approve = true, user.delete = true
```

A permission that no role mentions is not in the result, so check permissions with a default of `false`:

```java
boolean canDelete = effective.getOrDefault("user.delete", false);
```

## Rules

- Permissions are additive. If any role grants a permission, the user has it.
- `false` means "this role does not grant it", not "deny it". It never overrides a `true` from another role.
- All roles are equal, so their order does not matter.
- No roles means no permissions.
- A `null` value counts as `false`. A `null` role or permission name is rejected.
