package dev.stockman.foundation.retry.spring;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.convert.ApplicationConversionService;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.retry.RetryException;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.util.backoff.ExponentialBackOff;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Each configuration test runs with and without the ConversionService that Spring Boot adds,
 * because it changes how comma-separated and empty properties are converted.
 */
class RetryDefaultsTest {

    @Test
    @DisplayName("It should create a default template without any arguments")
    void testFactoryDefaults() {
        assertDefaults(new RetryFactory().create().getRetryPolicy());
    }

    @Test
    void testBuilderDefaultsAndSingleOverride() {
        assertDefaults(RetryFactory.builder().build().getRetryPolicy());
        var policy = RetryFactory.builder().maxRetries(7).build().getRetryPolicy();
        assertBackOff(policy, 100, 5000, 2, 7, 10);
        assertThat(policy.getTimeout()).isEqualTo(Duration.ofMinutes(5));
        assertThat(policy.shouldRetry(new IOException())).isTrue();
    }

    @Test
    void testBuilderOverrides() {
        var builder = RetryFactory.builder()
                .retryableExceptions(List.of(IOException.class))
                .nonRetryableExceptions(List.of(FileNotFoundException.class))
                .initialInterval(50).maxInterval(1000).multiplier(3).maxRetries(1)
                .jitter(5).timeout(0).traverseCauses(false);
        RetryTemplate template = builder.build();
        builder.maxRetries(2).retryableExceptions(List.of(IllegalStateException.class));
        var policy = template.getRetryPolicy();

        assertBackOff(policy, 50, 1000, 3, 1, 5);
        assertThat(policy.getTimeout()).isEqualTo(Duration.ZERO);
        assertThat(policy.shouldRetry(new IOException())).isTrue();
        assertThat(policy.shouldRetry(new FileNotFoundException())).isFalse();
        assertThat(policy.shouldRetry(new IllegalStateException(new IOException()))).isFalse();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("It should use the defaults when no properties are set")
    void testNoProperties(boolean conversionService) {
        assertDefaults(policy(conversionService, Map.of()));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("It should keep the other defaults when one property is overridden")
    void testSingleOverride(boolean conversionService) {
        RetryPolicy policy = policy(conversionService, Map.of("retry.maxRetries", "7"));

        assertBackOff(policy, 100, 5000, 2, 7, 10);
        assertThat(policy.shouldRetry(new IOException())).isTrue();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("It should override every numeric default")
    void testNumericOverrides(boolean conversionService) {
        RetryPolicy policy = policy(conversionService, Map.of(
                "retry.initialInterval", "50",
                "retry.maxInterval", "1000",
                "retry.multiplier", "3",
                "retry.maxRetries", "1",
                "retry.jitter", "5"));

        assertBackOff(policy, 50, 1000, 3, 1, 5);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("It should only retry the listed exceptions when inclusions are overridden")
    void testInclusions(boolean conversionService) {
        RetryPolicy policy = policy(conversionService, Map.of(
                "retry.retryableExceptions", "java.io.IOException, java.lang.IllegalStateException"));

        assertThat(policy.shouldRetry(new IOException())).isTrue();
        assertThat(policy.shouldRetry(new IllegalStateException())).isTrue();
        assertThat(policy.shouldRetry(new IllegalArgumentException())).isFalse();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("It should retry everything except the listed exceptions when exclusions are overridden")
    void testExclusions(boolean conversionService) {
        RetryPolicy policy = policy(conversionService, Map.of(
                "retry.nonRetryableExceptions", "java.lang.IllegalArgumentException,java.lang.IllegalStateException"));

        assertThat(policy.shouldRetry(new IOException())).isTrue();
        assertThat(policy.shouldRetry(new IllegalArgumentException())).isFalse();
        assertThat(policy.shouldRetry(new IllegalStateException())).isFalse();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("It should match nested causes by default and when traverseCauses is true")
    void testTraverseCauses(boolean conversionService) {
        for (Map<String, Object> setting : List.<Map<String, Object>>of(Map.of(), Map.of("retry.traverseCauses", "true"))) {
            RetryPolicy inclusions = policy(conversionService, with(setting, "retry.retryableExceptions", "java.io.IOException"));
            assertThat(inclusions.shouldRetry(new IOException())).isTrue();
            assertThat(inclusions.shouldRetry(new IllegalStateException(new IOException()))).isTrue();

            RetryPolicy exclusions = policy(conversionService, with(setting, "retry.nonRetryableExceptions", "java.lang.IllegalStateException"));
            assertThat(exclusions.shouldRetry(new IllegalStateException())).isFalse();
            assertThat(exclusions.shouldRetry(new RuntimeException(new IllegalStateException()))).isFalse();
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("It should only match the thrown exception when traverseCauses is false")
    void testTopLevelOnly(boolean conversionService) {
        Map<String, Object> setting = Map.of("retry.traverseCauses", "false");

        RetryPolicy inclusions = policy(conversionService, with(setting, "retry.retryableExceptions", "java.io.IOException"));
        assertThat(inclusions.shouldRetry(new IOException())).isTrue();
        assertThat(inclusions.shouldRetry(new FileNotFoundException())).isTrue();
        assertThat(inclusions.shouldRetry(new IllegalStateException(new IOException()))).isFalse();

        RetryPolicy exclusions = policy(conversionService, with(setting, "retry.nonRetryableExceptions", "java.lang.IllegalStateException"));
        assertThat(exclusions.shouldRetry(new IllegalStateException())).isFalse();
        assertThat(exclusions.shouldRetry(new RuntimeException(new IllegalStateException()))).isTrue();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("It should give exclusions priority for the thrown exception when traverseCauses is false")
    void testTopLevelOnlyExclusionPriority(boolean conversionService) {
        RetryPolicy policy = policy(conversionService, Map.of(
                "retry.traverseCauses", "false",
                "retry.retryableExceptions", "java.io.IOException",
                "retry.nonRetryableExceptions", "java.io.FileNotFoundException"));

        assertThat(policy.shouldRetry(new FileNotFoundException())).isFalse();
        assertThat(policy.shouldRetry(new IOException(new FileNotFoundException()))).isTrue();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("It should keep every other default when traverseCauses is false")
    void testTopLevelOnlyKeepsDefaults(boolean conversionService) {
        assertDefaults(policy(conversionService, Map.of("retry.traverseCauses", "false")));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("It should override the timeout and keep the other defaults")
    void testTimeoutOverride(boolean conversionService) {
        RetryPolicy policy = policy(conversionService, Map.of("retry.timeout", "60000"));

        assertThat(policy.getTimeout()).isEqualTo(Duration.ofMinutes(1));
        assertBackOff(policy, 100, 5000, 2, 3, 10);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("It should have no time limit when the timeout is zero")
    void testTimeoutDisabled(boolean conversionService) {
        assertThat(policy(conversionService, Map.of("retry.timeout", "0")).getTimeout()).isEqualTo(Duration.ZERO);
    }

    @Test
    @DisplayName("It should stop retrying when the next delay would exceed the timeout")
    void testTimeoutStopsRetries() {
        var attempts = new AtomicInteger();
        // The 60 second delay is longer than the 30 second timeout, so Spring gives up without waiting.
        var template = new RetryFactory(List.of(), List.of(), 60_000, 60_000, 1, 3, 0, 30_000, true).create();

        assertThatThrownBy(() -> template.execute(() -> {
            attempts.incrementAndGet();
            throw new IllegalStateException("Test exception");
        })).isInstanceOf(RetryException.class).hasCauseInstanceOf(IllegalStateException.class);
        assertThat(attempts).hasValue(1);
    }

    private static Map<String, Object> with(Map<String, Object> properties, String name, String value) {
        Map<String, Object> result = new HashMap<>(properties);
        result.put(name, value);
        return result;
    }

    private static RetryPolicy policy(boolean conversionService, Map<String, Object> properties) {
        try (var context = new AnnotationConfigApplicationContext()) {
            if (conversionService) {
                context.getBeanFactory().setConversionService(ApplicationConversionService.getSharedInstance());
            }
            context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("test", properties));
            context.register(RetryConfiguration.class);
            context.refresh();
            return context.getBean(RetryTemplate.class).getRetryPolicy();
        }
    }

    private static void assertDefaults(RetryPolicy policy) {
        assertBackOff(policy, 100, 5000, 2, 3, 10);
        assertThat(policy.getTimeout()).isEqualTo(Duration.ofMinutes(5));
        assertThat(policy.shouldRetry(new RuntimeException())).isTrue();
        assertThat(policy.shouldRetry(new IOException())).isTrue();
        assertThat(policy.shouldRetry(new InterruptedException())).isTrue();
        assertThat(policy.shouldRetry(new OutOfMemoryError())).isTrue();
    }

    private static void assertBackOff(RetryPolicy policy, long initialInterval, long maxInterval, double multiplier, long maxRetries, long jitter) {
        assertThat(policy.getBackOff()).isInstanceOfSatisfying(ExponentialBackOff.class, backOff -> {
            assertThat(backOff.getInitialInterval()).isEqualTo(initialInterval);
            assertThat(backOff.getMaxInterval()).isEqualTo(maxInterval);
            assertThat(backOff.getMultiplier()).isEqualTo(multiplier);
            assertThat(backOff.getMaxAttempts()).isEqualTo(maxRetries);
            assertThat(backOff.getJitter()).isEqualTo(jitter);
        });
    }
}
