# Foundation RBAC Utils

Combines the permissions of a user's roles into one effective set.

| Class | Use it for | Needs |
|---|---|---|
| `RolePermissions` | A flat map of permission names | Only the JDK |
| `JsonRolePermissions` | Nested JSON objects of any depth | Jackson 3, provided by your application |

## Flat permissions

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

## Nested JSON permissions

Each role is a JSON object. Its properties are booleans or further objects, to any depth:

```java
import dev.stockman.foundation.rbac.JsonRolePermissions;

JsonNode editor = objectMapper.readTree("""
        {"profiler": {"edit": true, "publish": false}, "manager": false}
        """);
JsonNode publisher = objectMapper.readTree("""
        {"profiler": {"publish": true}, "mapper": {"publish": true}}
        """);

ObjectNode effective = JsonRolePermissions.merge(List.of(editor, publisher));
// {"profiler": {"edit": true, "publish": true}, "manager": false, "mapper": {"publish": true}}
```

Check a permission by its path. Anything missing is `false`:

```java
boolean canPublish = effective.at("/profiler/publish").asBoolean(false);
```

These are rejected with an `IllegalArgumentException` that names the permission:

- Numbers, strings and arrays.
- A permission that is a boolean in one role and an object in another, because there is no safe way to combine them.

## Rules

- Permissions are additive. If any role grants a permission, the user has it.
- `false` means "this role does not grant it", not "deny it". It never overrides a `true` from another role.
- All roles are equal, so their order does not matter.
- No roles means no permissions.
- A `null` value adds nothing. It counts as `false` unless another role has a value for the same permission.
- A `null` role or permission name is rejected.
