package dev.stockman.foundation.rbac;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JsonRolePermissionsTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final String EDITOR = """
            {
              "profiler": {"edit": true, "publish": false},
              "mapper": {"edit": true, "publish": true},
              "manager": false
            }
            """;

    @Test
    @DisplayName("It should return an empty object when there are no roles")
    void itShouldReturnAnEmptyObjectWhenThereAreNoRoles() {
        assertThat(merge()).isEqualTo(json("{}"));
    }

    @Test
    @DisplayName("It should return the permissions of a single role unchanged")
    void itShouldReturnThePermissionsOfASingleRoleUnchanged() {
        assertThat(merge(EDITOR)).isEqualTo(json(EDITOR));
    }

    @Test
    @DisplayName("It should combine nested permissions so that true always wins")
    void itShouldCombineNestedPermissionsSoThatTrueAlwaysWins() {
        assertMerged("""
                {
                  "profiler": {"edit": true, "publish": true},
                  "mapper": {"edit": true, "publish": true, "delete": false},
                  "manager": true,
                  "reports": {"view": true}
                }
                """, EDITOR, """
                {
                  "profiler": {"edit": false, "publish": true},
                  "mapper": {"publish": false, "delete": false},
                  "manager": true,
                  "reports": {"view": true}
                }
                """);
    }

    @Test
    @DisplayName("It should combine permissions at any depth")
    void itShouldCombinePermissionsAtAnyDepth() {
        int depth = 100;
        assertMerged(nested(depth, "{\"a\":true,\"b\":true,\"c\":false}"),
                nested(depth, "{\"a\":true,\"b\":false}"),
                nested(depth, "{\"b\":true,\"c\":false}"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "{\"a\":null}         | {}                  | {\"a\":false}",
            "{\"a\":null}         | {\"a\":null}        | {\"a\":false}",
            "{\"a\":null}         | {\"a\":true}        | {\"a\":true}",
            "{\"a\":null}         | {\"a\":false}       | {\"a\":false}",
            "{\"a\":null}         | {\"a\":{\"b\":true}} | {\"a\":{\"b\":true}}",
            "{\"a\":{\"b\":null}} | {\"a\":{\"b\":true}} | {\"a\":{\"b\":true}}",
            "{\"a\":{}}           | {\"a\":{\"b\":true}} | {\"a\":{\"b\":true}}",
            "{\"a\":{}}           | {}                  | {\"a\":{}}"
    })
    @DisplayName("It should add nothing for null and empty values")
    void itShouldAddNothingForNullAndEmptyValues(String first, String second, String expected) {
        assertMerged(expected, first, second);
    }

    @ParameterizedTest
    @ValueSource(strings = {"1", "1.5", "\"true\"", "[]", "[true]"})
    @DisplayName("It should reject values that are not a boolean, object or null, and name the permission")
    void itShouldRejectUnsupportedValues(String value) {
        assertThatThrownBy(() -> merge("{\"a\":{\"b\":true}}", "{\"a\":{\"b\":" + value + "}}"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageStartingWith("Permission '/a/b' must be a boolean, an object or null but was ");
    }

    @ParameterizedTest
    @ValueSource(strings = {"true", "false"})
    @DisplayName("It should reject a permission that is a boolean in one role and an object in another")
    void itShouldRejectMismatchedStructures(String value) {
        String bool = "{\"a\":" + value + "}";
        String object = "{\"a\":{\"b\":true}}";

        for (JsonNode[] roles : new JsonNode[][]{{json(bool), json(object)}, {json(object), json(bool)}}) {
            assertThatThrownBy(() -> JsonRolePermissions.merge(List.of(roles)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Permission '/a' is a boolean in one role and an object in another");
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "true", "[]", "\"admin\""})
    @DisplayName("It should reject a role that is not a JSON object")
    void itShouldRejectARoleThatIsNotAJsonObject(String role) {
        assertThatThrownBy(() -> merge(role))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageStartingWith("Role must be a JSON object but was ");
    }

    @Test
    @DisplayName("It should reject null roles")
    void itShouldRejectNullRoles() {
        assertThatThrownBy(() -> JsonRolePermissions.merge(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("roles must not be null");
        assertThatThrownBy(() -> JsonRolePermissions.merge(Arrays.asList(json("{}"), null)))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("role must not be null");
    }

    @Test
    @DisplayName("It should not share state with the roles")
    void itShouldNotShareStateWithTheRoles() {
        JsonNode role = json(EDITOR);

        JsonRolePermissions.merge(List.of(role)).withObject("/profiler").put("publish", true);

        assertThat(role).isEqualTo(json(EDITOR));
    }

    /** Checks the result with the roles in both orders. */
    private static void assertMerged(String expected, String first, String second) {
        assertThat(merge(first, second)).isEqualTo(json(expected));
        assertThat(merge(second, first)).isEqualTo(json(expected));
    }

    private static JsonNode merge(String... roles) {
        return JsonRolePermissions.merge(Stream.of(roles).map(JsonRolePermissionsTest::json).toList());
    }

    private static JsonNode json(String json) {
        return MAPPER.readTree(json);
    }

    private static String nested(int depth, String json) {
        return "{\"n\":".repeat(depth) + json + "}".repeat(depth);
    }
}
