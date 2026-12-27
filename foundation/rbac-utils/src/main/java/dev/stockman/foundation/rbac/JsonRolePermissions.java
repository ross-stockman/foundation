package dev.stockman.foundation.rbac;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Combines the permissions of a user's roles when they are nested JSON objects.
 * <p>Follows the same rules as {@link RolePermissions}, applied at every level: a permission is granted
 * if any role grants it, and no role has priority over another.
 * <p>Requires Jackson 3 on the classpath. {@link RolePermissions} does not.
 */
public final class JsonRolePermissions {

    private JsonRolePermissions() {
    }

    /**
     * Merges the permissions of zero or more roles into one effective set of permissions.
     * <p>Every property must be a boolean, {@code null} or another object following the same rule, to any depth.
     * A {@code null} property adds nothing: it is {@code false} unless another role has a value for it.
     * The order of the roles does not affect the result.
     *
     * @param roles the permissions of each role, each a JSON object
     * @return a new object with every permission named by any role; empty if there are no roles
     * @throws NullPointerException     if {@code roles} or any role is {@code null}
     * @throws IllegalArgumentException if a role is not a JSON object, a property has an unsupported type,
     *                                  or a property is a boolean in one role and an object in another
     */
    public static ObjectNode merge(Collection<? extends JsonNode> roles) {
        Objects.requireNonNull(roles, "roles must not be null");

        for (JsonNode role : roles) {
            Objects.requireNonNull(role, "role must not be null");
            if (!role.isObject()) {
                throw new IllegalArgumentException("Role must be a JSON object but was " + role.getNodeType());
            }
        }
        return mergeObjects(roles, "");
    }

    private static ObjectNode mergeObjects(Collection<? extends JsonNode> objects, String path) {
        // Group the values by property name first, so the result cannot depend on the order of the roles.
        Map<String, List<JsonNode>> valuesByName = new LinkedHashMap<>();
        for (JsonNode object : objects) {
            object.properties().forEach(property ->
                    valuesByName.computeIfAbsent(property.getKey(), _ -> new ArrayList<>()).add(property.getValue()));
        }

        ObjectNode merged = JsonNodeFactory.instance.objectNode();
        valuesByName.forEach((name, values) -> merged.set(name, mergeValues(values, path + "/" + name)));
        return merged;
    }

    private static JsonNode mergeValues(List<JsonNode> values, String path) {
        List<JsonNode> booleans = new ArrayList<>();
        List<JsonNode> objects = new ArrayList<>();
        for (JsonNode value : values) {
            if (value.isBoolean()) {
                booleans.add(value);
            } else if (value.isObject()) {
                objects.add(value);
            } else if (!value.isNull()) {
                throw new IllegalArgumentException(
                        "Permission '" + path + "' must be a boolean, an object or null but was " + value.getNodeType());
            }
        }

        if (!booleans.isEmpty() && !objects.isEmpty()) {
            throw new IllegalArgumentException("Permission '" + path + "' is a boolean in one role and an object in another");
        }
        if (!objects.isEmpty()) {
            return mergeObjects(objects, path);
        }
        return JsonNodeFactory.instance.booleanNode(booleans.stream().anyMatch(JsonNode::booleanValue));
    }
}
