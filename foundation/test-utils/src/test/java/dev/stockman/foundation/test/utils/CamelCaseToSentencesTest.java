package dev.stockman.foundation.test.utils;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.lang.reflect.Method;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Camel Case to Sentences Generator Tests")
class CamelCaseToSentencesTest {

    private final CamelCaseToSentences generator = new CamelCaseToSentences();

    @Test
    @DisplayName("It should convert camelCase method name to a sentence")
    void itShouldConvertCamelCaseToSentence() throws NoSuchMethodException {
        Method method = TestClass.class.getDeclaredMethod("shouldDoSomething");
        String displayName = generator.generateDisplayNameForMethod(Collections.emptyList(), TestClass.class, method);
        assertThat(displayName).isEqualTo("Should Do Something");
    }

    @Test
    @DisplayName("It should capitalize the first letter of a single word method name")
    void itShouldHandleSingleWord() throws NoSuchMethodException {
        Method method = TestClass.class.getDeclaredMethod("test");
        String displayName = generator.generateDisplayNameForMethod(Collections.emptyList(), TestClass.class, method);
        assertThat(displayName).isEqualTo("Test");
    }

    @Test
    @DisplayName("It should handle acronyms correctly based on camelCase transitions")
    void itShouldHandleAcronyms() throws NoSuchMethodException {
        Method method = TestClass.class.getDeclaredMethod("jsonParser");
        String displayName = generator.generateDisplayNameForMethod(Collections.emptyList(), TestClass.class, method);
        assertThat(displayName).isEqualTo("Json Parser");
    }

    @CamelCaseDisplayNameGenerator
    static class AnnotatedTestClass {
        void itShouldWork() {}
    }

    static class TestClass {
        void shouldDoSomething() {}
        void test() {}
        void jsonParser() {}
    }
}
