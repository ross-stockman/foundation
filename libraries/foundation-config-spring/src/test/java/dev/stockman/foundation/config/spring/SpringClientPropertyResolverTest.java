package dev.stockman.foundation.config.spring;

import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.Environment;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("Spring Client Property Resolver Unit Tests")
class SpringClientPropertyResolverTest {

    private Environment environment;
    private SpringClientPropertyResolver resolver;

    @BeforeEach
    void setUp() {
        environment = mock(Environment.class);
        // Concrete implementation for testing purposes
        resolver = new SpringClientPropertyResolver(environment) {
            @Override
            protected String resolveKey(@NonNull String clientId, @NonNull String propertyName) {
                return "test_" + clientId + "_" + propertyName;
            }
        };
    }

    @Test
    @DisplayName("It should resolve a property using Spring Environment")
    void itShouldResolvePropertyUsingSpringEnvironment() {
        when(environment.getProperty("test_7509_someKey")).thenReturn("someValue");

        Optional<String> result = resolver.resolve("7509", "someKey");

        assertThat(result).isPresent().contains("someValue");
    }

    @Test
    @DisplayName("It should return empty when property is missing in Environment")
    void itShouldReturnEmptyWhenPropertyIsMissingInEnvironment() {
        when(environment.getProperty("test_2541_missingProperty")).thenReturn(null);

        Optional<String> result = resolver.resolve("2541", "missingProperty");

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("It should return empty when clientId is null")
    void itShouldReturnEmptyWhenClientIdIsNull() {
        Optional<String> result = resolver.resolve(null, "someKey");

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("It should return empty when propertyName is null")
    void itShouldReturnEmptyWhenPropertyNameIsNull() {
        Optional<String> result = resolver.resolve("7509", null);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("It should return empty when clientId and propertyName are null")
    void itShouldReturnEmptyWhenBothAreNull() {
        Optional<String> result = resolver.resolve(null, null);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("It should throw NullPointerException when environment is null")
    void itShouldThrowExceptionWhenEnvironmentIsNull() {
        assertThatThrownBy(() -> new SpringClientPropertyResolver(null) {
            @Override
            protected String resolveKey(String clientId, String propertyName) {
                return "";
            }
        }).isInstanceOf(NullPointerException.class)
                .hasMessage("environment cannot be null");
    }
}
