package dev.stockman.foundation.retry.spring;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.AppenderBase;
import dev.stockman.foundation.retry.api.Retry;
import dev.stockman.foundation.retry.api.RetryException;
import org.junit.jupiter.api.*;
import org.mockito.Mockito;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@SpringJUnitConfig(classes = RetryConfiguration.class)
@TestPropertySource(properties = {
        "retry.maxRetries=2",
        "retry.initialInterval=50",
        "retry.multiplier=2",
        "retry.maxInterval=1000",
        "retry.jitter=10",
        "retry.retryableExceptions=java.lang.RuntimeException",
        "retry.nonRetryableExceptions=java.lang.IllegalArgumentException"
})
public class RetryConfigurationTest {

    @Autowired
    private RetryTemplate retryTemplate;

    private final RetryableService retryableService = Mockito.mock(RetryableService.class);
    private Retry retry;
    private TestLogAppender logAppender;

    @BeforeEach
    void setup() {
        retry = new SpringRetryTemplateAdapter(retryTemplate);

        Logger logger = (Logger) LoggerFactory.getLogger(RetryLoggerListener.class);
        logAppender = new TestLogAppender();
        logAppender.start();
        logger.setLevel(Level.DEBUG);
        logger.addAppender(logAppender);
    }

    @Nested
    class RetryableStringOutput {

        @Test
        @DisplayName("It should execute without errors and return the expected string")
        void testNoErrors() {
            Mockito.when(retryableService.testString()).thenReturn("No errors");

            Assertions.assertAll(
                    () -> Assertions.assertEquals("No errors", retry.anonymous().call(retryableService::testString).execute()),
                    () -> Assertions.assertEquals("No errors", retry.anonymous().call(retryableService::testString).invoke()),
                    () -> Assertions.assertEquals("No errors", retry.anonymous().call(retryableService::testString).fallback(_ -> "Fallback"))
            );

            Mockito.verify(retryableService, Mockito.times(3)).testString();
        }

        @Test
        @DisplayName("It should retry on a retryable exception")
        void testRetryableException() {
            Mockito.when(retryableService.testString()).thenThrow(new RuntimeException("Test exception"));

            Assertions.assertAll(
                    () -> Assertions.assertThrows(RuntimeException.class, () -> retry.anonymous().call(retryableService::testString).execute()),
                    () -> Assertions.assertThrows(RuntimeException.class, () -> retry.anonymous().call(retryableService::testString).invoke()),
                    () -> Assertions.assertEquals("Fallback", retry.anonymous().call(retryableService::testString).fallback(_ -> "Fallback"))
            );

            Mockito.verify(retryableService, Mockito.times(9)).testString();
        }

        @Test
        @DisplayName("It should not retry on a non-retryable exception")
        void testNonRetryableException() {
            Mockito.when(retryableService.testString()).thenThrow(new IllegalArgumentException("Test exception"));

            Assertions.assertAll(
                    () -> Assertions.assertThrows(IllegalArgumentException.class, () -> retry.anonymous().call(retryableService::testString).execute()),
                    () -> Assertions.assertThrows(RetryException.class, () -> retry.anonymous().call(retryableService::testString).invoke()),
                    () -> Assertions.assertEquals("Fallback", retry.anonymous().call(retryableService::testString).fallback(_ -> "Fallback"))
            );

            Mockito.verify(retryableService, Mockito.times(3)).testString();
        }

        @Test
        @DisplayName("It should succeed after a single retry")
        void testRetryThenSuccess() {
            Mockito.when(retryableService.testString())
                    .thenThrow(new RuntimeException("Test exception"))
                    .thenReturn("Retry once, then succeed")
                    .thenThrow(new RuntimeException("Test exception"))
                    .thenReturn("Retry once, then succeed")
                    .thenThrow(new RuntimeException("Test exception"))
                    .thenReturn("Retry once, then succeed");

            Assertions.assertAll(
                    () -> Assertions.assertEquals("Retry once, then succeed", retry.anonymous().call(retryableService::testString).execute()),
                    () -> Assertions.assertEquals("Retry once, then succeed", retry.anonymous().call(retryableService::testString).invoke()),
                    () -> Assertions.assertEquals("Retry once, then succeed", retry.anonymous().call(retryableService::testString).fallback(_ -> "Fallback"))
            );

            Mockito.verify(retryableService, Mockito.times(6)).testString();
        }

        @Test
        @DisplayName("It should succeed after two retries")
        void testRetryTwiceThenSuccess() {
            Mockito.when(retryableService.testString())
                    .thenThrow(new RuntimeException("Test exception"))
                    .thenThrow(new RuntimeException("Test exception"))
                    .thenReturn("Retry once, then succeed")
                    .thenThrow(new RuntimeException("Test exception"))
                    .thenThrow(new RuntimeException("Test exception"))
                    .thenReturn("Retry once, then succeed")
                    .thenThrow(new RuntimeException("Test exception"))
                    .thenThrow(new RuntimeException("Test exception"))
                    .thenReturn("Retry once, then succeed");

            Assertions.assertAll(
                    () -> Assertions.assertEquals("Retry once, then succeed", retry.anonymous().call(retryableService::testString).execute()),
                    () -> Assertions.assertEquals("Retry once, then succeed", retry.anonymous().call(retryableService::testString).invoke()),
                    () -> Assertions.assertEquals("Retry once, then succeed", retry.anonymous().call(retryableService::testString).fallback(_ -> "Fallback"))
            );

            Mockito.verify(retryableService, Mockito.times(9)).testString();
        }

        @Test
        @DisplayName("It should stop retrying when a non-retryable exception occurs after a retry")
        void testRetryThenNonRetryable() {
            Mockito.when(retryableService.testString())
                    .thenThrow(new RuntimeException("Test exception"))
                    .thenThrow(new IllegalArgumentException("Test exception"))
                    .thenThrow(new RuntimeException("Test exception"))
                    .thenThrow(new IllegalArgumentException("Test exception"))
                    .thenThrow(new RuntimeException("Test exception"))
                    .thenThrow(new IllegalArgumentException("Test exception"));

            Assertions.assertAll(
                    () -> Assertions.assertThrows(IllegalArgumentException.class, () -> retry.anonymous().call(retryableService::testString).execute()),
                    () -> Assertions.assertThrows(RetryException.class, () -> retry.anonymous().call(retryableService::testString).invoke()),
                    () -> Assertions.assertEquals("Fallback", retry.anonymous().call(retryableService::testString).fallback(_ -> "Fallback"))
            );

            Mockito.verify(retryableService, Mockito.times(6)).testString();
        }

        @Test
        @DisplayName("It should stop retrying when a non-retryable exception occurs after two retries")
        void testRetryTwiceThenNonRetryable() {
            Mockito.when(retryableService.testString())
                    .thenThrow(new RuntimeException("Test exception"))
                    .thenThrow(new RuntimeException("Test exception"))
                    .thenThrow(new IllegalArgumentException("Test exception"))
                    .thenThrow(new RuntimeException("Test exception"))
                    .thenThrow(new RuntimeException("Test exception"))
                    .thenThrow(new IllegalArgumentException("Test exception"))
                    .thenThrow(new RuntimeException("Test exception"))
                    .thenThrow(new RuntimeException("Test exception"))
                    .thenThrow(new IllegalArgumentException("Test exception"));

            Assertions.assertAll(
                    () -> Assertions.assertThrows(IllegalArgumentException.class, () -> retry.anonymous().call(retryableService::testString).execute()),
                    () -> Assertions.assertThrows(RetryException.class, () -> retry.anonymous().call(retryableService::testString).invoke()),
                    () -> Assertions.assertEquals("Fallback", retry.anonymous().call(retryableService::testString).fallback(_ -> "Fallback"))
            );

            Mockito.verify(retryableService, Mockito.times(9)).testString();
        }
    }

    @Nested
    class RetryableVoidOutput {

        @Test
        @DisplayName("It should execute a void method without errors")
        void testNoErrors() {
            Mockito.doAnswer(_ -> null).when(retryableService).testVoid();

            Assertions.assertAll(
                    () -> Assertions.assertDoesNotThrow(() -> retry.anonymous().run(retryableService::testVoid).execute()),
                    () -> Assertions.assertDoesNotThrow(() -> retry.anonymous().run(retryableService::testVoid).invoke()),
                    () -> Assertions.assertDoesNotThrow(() -> retry.anonymous().run(retryableService::testVoid).fallback(_ -> {}))
            );

            Mockito.verify(retryableService, Mockito.times(3)).testVoid();
        }

        @Test
        @DisplayName("It should retry a void method on a retryable exception")
        void testRetryableException() {
            Mockito.doAnswer(_ -> {
                throw new RuntimeException("Test exception");
            }).when(retryableService).testVoid();

            Assertions.assertAll(
                    () -> Assertions.assertThrows(RuntimeException.class, () -> retry.anonymous().run(retryableService::testVoid).execute()),
                    () -> Assertions.assertThrows(RetryException.class, () -> retry.anonymous().run(retryableService::testVoid).invoke()),
                    () -> Assertions.assertDoesNotThrow(() -> retry.anonymous().run(retryableService::testVoid).fallback(_ -> {}))
            );

            Mockito.verify(retryableService, Mockito.times(9)).testVoid();
        }

        @Test
        @DisplayName("It should not retry a void method on a non-retryable exception")
        void testNonRetryableException() {
            Mockito.doAnswer(_ -> {
                throw new IllegalArgumentException("Test exception");
            }).when(retryableService).testVoid();

            Assertions.assertAll(
                    () -> Assertions.assertThrows(IllegalArgumentException.class, () -> retry.anonymous().run(retryableService::testVoid).execute()),
                    () -> Assertions.assertThrows(RetryException.class, () -> retry.anonymous().run(retryableService::testVoid).invoke()),
                    () -> Assertions.assertDoesNotThrow(() -> retry.anonymous().run(retryableService::testVoid).fallback(_ -> {}))
            );

            Mockito.verify(retryableService, Mockito.times(3)).testVoid();
        }

        @Test
        @DisplayName("It should succeed with a void method after a single retry")
        void testRetryThenSuccess() {
            Mockito.doAnswer(_ -> {
                throw new RuntimeException("Test exception");
            }).doAnswer(_ -> null).doAnswer(_ -> {
                throw new RuntimeException("Test exception");
            }).doAnswer(_ -> null).doAnswer(_ -> {
                throw new RuntimeException("Test exception");
            }).doAnswer(_ -> null).when(retryableService).testVoid();

            Assertions.assertAll(
                    () -> Assertions.assertDoesNotThrow(() -> retry.anonymous().run(retryableService::testVoid).execute()),
                    () -> Assertions.assertDoesNotThrow(() -> retry.anonymous().run(retryableService::testVoid).invoke()),
                    () -> Assertions.assertDoesNotThrow(() -> retry.anonymous().run(retryableService::testVoid).fallback(_ -> {}))
            );

            Mockito.verify(retryableService, Mockito.times(6)).testVoid();
        }

        @Test
        @DisplayName("It should succeed with a void method after two retries")
        void testRetryTwiceThenSuccess() {
            Mockito.doAnswer(_ -> {
                throw new RuntimeException("Test exception");
            }).doAnswer(_ -> {
                throw new RuntimeException("Test exception");
            }).doAnswer(_ -> null).doAnswer(_ -> {
                throw new RuntimeException("Test exception");
            }).doAnswer(_ -> {
                throw new RuntimeException("Test exception");
            }).doAnswer(_ -> null).doAnswer(_ -> {
                throw new RuntimeException("Test exception");
            }).doAnswer(_ -> {
                throw new RuntimeException("Test exception");
            }).doAnswer(_ -> null).when(retryableService).testVoid();

            Assertions.assertAll(
                    () -> Assertions.assertDoesNotThrow(() -> retry.anonymous().run(retryableService::testVoid).execute()),
                    () -> Assertions.assertDoesNotThrow(() -> retry.anonymous().run(retryableService::testVoid).invoke()),
                    () -> Assertions.assertDoesNotThrow(() -> retry.anonymous().run(retryableService::testVoid).fallback(_ -> {}))
            );

            Mockito.verify(retryableService, Mockito.times(9)).testVoid();
        }

        @Test
        @DisplayName("It should stop retrying a void method when a non-retryable exception occurs after a retry")
        void testRetryThenNonRetryable() {
            Mockito.doAnswer(_ -> {
                throw new RuntimeException("Test exception");
            }).doAnswer(_ -> {
                throw new IllegalArgumentException("Test exception");
            }).doAnswer(_ -> {
                throw new RuntimeException("Test exception");
            }).doAnswer(_ -> {
                throw new IllegalArgumentException("Test exception");
            }).doAnswer(_ -> {
                throw new RuntimeException("Test exception");
            }).doAnswer(_ -> {
                throw new IllegalArgumentException("Test exception");
            }).when(retryableService).testVoid();

            Assertions.assertAll(
                    () -> Assertions.assertThrows(IllegalArgumentException.class, () -> retry.anonymous().run(retryableService::testVoid).execute()),
                    () -> Assertions.assertThrows(RetryException.class, () -> retry.anonymous().run(retryableService::testVoid).invoke()),
                    () -> Assertions.assertDoesNotThrow(() -> retry.anonymous().run(retryableService::testVoid).fallback(_ -> {}))
            );

            Mockito.verify(retryableService, Mockito.times(6)).testVoid();
        }

        @Test
        @DisplayName("It should stop retrying a void method when a non-retryable exception occurs after two retries")
        void testRetryTwiceThenNonRetryable() {
            Mockito.doAnswer(_ -> {
                throw new RuntimeException("Test exception");
            }).doAnswer(_ -> {
                throw new RuntimeException("Test exception");
            }).doAnswer(_ -> {
                throw new IllegalArgumentException("Test exception");
            }).doAnswer(_ -> {
                throw new RuntimeException("Test exception");
            }).doAnswer(_ -> {
                throw new RuntimeException("Test exception");
            }).doAnswer(_ -> {
                throw new IllegalArgumentException("Test exception");
            }).doAnswer(_ -> {
                throw new RuntimeException("Test exception");
            }).doAnswer(_ -> {
                throw new RuntimeException("Test exception");
            }).doAnswer(_ -> {
                throw new IllegalArgumentException("Test exception");
            }).when(retryableService).testVoid();

            Assertions.assertAll(
                    () -> Assertions.assertThrows(IllegalArgumentException.class, () -> retry.anonymous().run(retryableService::testVoid).execute()),
                    () -> Assertions.assertThrows(RetryException.class, () -> retry.anonymous().run(retryableService::testVoid).invoke()),
                    () -> Assertions.assertDoesNotThrow(() -> retry.anonymous().run(retryableService::testVoid).fallback(_ -> {}))
            );

            Mockito.verify(retryableService, Mockito.times(9)).testVoid();

        }

    }

    @Nested
    class RetryListener {

        @Test
        @DisplayName("It should log a first attempt success at debug level")
        void testNoErrors() {
            Mockito.doAnswer(_ -> null).when(retryableService).testVoid();

            retry.named("testNoErrors").run(retryableService::testVoid).fallback(_ -> {});

            Mockito.verify(retryableService, Mockito.times(1)).testVoid();
            assertEvents(
                    new Event(Level.DEBUG, EventType.SUCCEEDED, 1, 3, null, "testNoErrors")
            );
        }

        @Test
        @DisplayName("It should warn when a retryable exception has no attempts left")
        void testRetryableException() {
            Mockito.doAnswer(_ -> {
                throw new RuntimeException("Test exception");
            }).when(retryableService).testVoid();

            retry.named("testRetryableException").run(retryableService::testVoid).fallback(_ -> {});

            Mockito.verify(retryableService, Mockito.times(3)).testVoid();
            assertEvents(
                    new Event(Level.INFO, EventType.WILL_RETRY, 1, 3, RuntimeException.class, "testRetryableException"),
                    new Event(Level.INFO, EventType.WILL_RETRY, 2, 3, RuntimeException.class, "testRetryableException"),
                    new Event(Level.WARN, EventType.NO_ATTEMPTS_LEFT, 3, 3, RuntimeException.class, "testRetryableException")
            );
        }

        @Test
        @DisplayName("It should warn when an exception is not retryable")
        void testNonRetryableException() {
            Mockito.doAnswer(_ -> {
                throw new IllegalArgumentException("Test exception");
            }).when(retryableService).testVoid();

            retry.named("testNonRetryableException").run(retryableService::testVoid).fallback(_ -> {});

            Mockito.verify(retryableService, Mockito.times(1)).testVoid();
            assertEvents(
                    new Event(Level.WARN, EventType.NOT_RETRYABLE, 1, 3, IllegalArgumentException.class, "testNonRetryableException")
            );
        }

        @Test
        @DisplayName("It should warn that an exception in neither list is not retryable")
        void testUnlistedException() {
            Mockito.doAnswer(_ -> {
                throw new Error("Test exception");
            }).when(retryableService).testVoid();

            retry.named("testUnlistedException").run(retryableService::testVoid).fallback(_ -> {});

            Mockito.verify(retryableService, Mockito.times(1)).testVoid();
            assertEvents(
                    new Event(Level.WARN, EventType.NOT_RETRYABLE, 1, 3, Error.class, "testUnlistedException")
            );
        }

        @Test
        @DisplayName("It should log a second attempt success at info level")
        void testRetryThenSuccess() {
            Mockito.doAnswer(_ -> {
                throw new RuntimeException("Test exception");
            }).doAnswer(_ -> null).when(retryableService).testVoid();

            retry.named("testRetryThenSuccess").run(retryableService::testVoid).fallback(_ -> {});

            Mockito.verify(retryableService, Mockito.times(2)).testVoid();
            assertEvents(
                    new Event(Level.INFO, EventType.WILL_RETRY, 1, 3, RuntimeException.class, "testRetryThenSuccess"),
                    new Event(Level.INFO, EventType.SUCCEEDED, 2, 3, null, "testRetryThenSuccess")
            );
        }

        @Test
        @DisplayName("It should log a third attempt success at info level")
        void testRetryTwiceThenSuccess() {
            Mockito.doAnswer(_ -> {
                throw new RuntimeException("Test exception");
            }).doAnswer(_ -> {
                throw new RuntimeException("Test exception");
            }).doAnswer(_ -> null).when(retryableService).testVoid();

            retry.named("testRetryTwiceThenSuccess").run(retryableService::testVoid).fallback(_ -> {});

            Mockito.verify(retryableService, Mockito.times(3)).testVoid();
            assertEvents(
                    new Event(Level.INFO, EventType.WILL_RETRY, 1, 3, RuntimeException.class, "testRetryTwiceThenSuccess"),
                    new Event(Level.INFO, EventType.WILL_RETRY, 2, 3, RuntimeException.class, "testRetryTwiceThenSuccess"),
                    new Event(Level.INFO, EventType.SUCCEEDED, 3, 3, null, "testRetryTwiceThenSuccess")
            );
        }

        @Test
        @DisplayName("It should warn when the second attempt is not retryable")
        void testRetryThenNonRetryable() {
            Mockito.doAnswer(_ -> {
                throw new RuntimeException("Test exception");
            }).doAnswer(_ -> {
                throw new IllegalArgumentException("Test exception");
            }).when(retryableService).testVoid();

            retry.named("testRetryThenNonRetryable").run(retryableService::testVoid).fallback(_ -> {});

            Mockito.verify(retryableService, Mockito.times(2)).testVoid();
            assertEvents(
                    new Event(Level.INFO, EventType.WILL_RETRY, 1, 3, RuntimeException.class, "testRetryThenNonRetryable"),
                    new Event(Level.WARN, EventType.NOT_RETRYABLE, 2, 3, IllegalArgumentException.class, "testRetryThenNonRetryable")
            );
        }

        @Test
        @DisplayName("It should report not retryable rather than no attempts left on the last attempt")
        void testRetryTwiceThenNonRetryable() {
            Mockito.doAnswer(_ -> {
                throw new RuntimeException("Test exception");
            }).doAnswer(_ -> {
                throw new RuntimeException("Test exception");
            }).doAnswer(_ -> {
                throw new IllegalArgumentException("Test exception");
            }).when(retryableService).testVoid();

            retry.named("testRetryTwiceThenNonRetryable").run(retryableService::testVoid).fallback(_ -> {});

            Mockito.verify(retryableService, Mockito.times(3)).testVoid();
            assertEvents(
                    new Event(Level.INFO, EventType.WILL_RETRY, 1, 3, RuntimeException.class, "testRetryTwiceThenNonRetryable"),
                    new Event(Level.INFO, EventType.WILL_RETRY, 2, 3, RuntimeException.class, "testRetryTwiceThenNonRetryable"),
                    new Event(Level.WARN, EventType.NOT_RETRYABLE, 3, 3, IllegalArgumentException.class, "testRetryTwiceThenNonRetryable")
            );
        }

        @Test
        @DisplayName("It should warn when interrupted while waiting to retry")
        void testInterrupted() {
            Mockito.doThrow(new RuntimeException("Test exception")).when(retryableService).testVoid();

            Thread.currentThread().interrupt();
            try {
                retry.named("testInterrupted").run(retryableService::testVoid).fallback(_ -> {});
            } finally {
                Thread.interrupted(); // clear the flag so it does not affect other tests
            }

            Mockito.verify(retryableService, Mockito.times(1)).testVoid();
            assertEvents(
                    new Event(Level.INFO, EventType.WILL_RETRY, 1, 3, RuntimeException.class, "testInterrupted"),
                    new Event(Level.WARN, EventType.INTERRUPTED, 1, 3, RuntimeException.class, "testInterrupted")
            );
        }

        @Test
        @DisplayName("It should warn when the retry timeout is exceeded")
        void testTimeout() {
            Mockito.doThrow(new RuntimeException("Test exception")).when(retryableService).testVoid();

            // The delay is longer than the timeout, so Spring gives up before the first retry.
            var template = new RetryTemplate(RetryPolicy.builder()
                    .maxRetries(2)
                    .delay(Duration.ofMinutes(1))
                    .timeout(Duration.ofSeconds(30))
                    .build());
            template.setRetryListener(new RetryLoggerListener(2));

            new SpringRetryTemplateAdapter(template).named("testTimeout").run(retryableService::testVoid).fallback(_ -> {});

            Mockito.verify(retryableService, Mockito.times(1)).testVoid();
            assertEvents(
                    new Event(Level.INFO, EventType.WILL_RETRY, 1, 3, RuntimeException.class, "testTimeout"),
                    new Event(Level.WARN, EventType.TIMED_OUT, 1, 3, RuntimeException.class, "testTimeout")
            );
        }

        private void assertEvents(Event... expected) {
            Assertions.assertEquals(List.of(expected), logAppender.getEvents().stream().map(Event::from).toList());
        }

    }

    private abstract static class RetryableService {
        public abstract String testString();
        public abstract void testVoid();
        @Retryable
        public abstract String testAnnotatedString();
        public abstract void testAnnotatedVoid();
    }

    // Custom appender to capture log events
    private static class TestLogAppender extends AppenderBase<ILoggingEvent> {

        private final List<ILoggingEvent> events = new ArrayList<>();

        @Override
        protected void append(ILoggingEvent eventObject) {
            events.add(eventObject);
        }

        public List<ILoggingEvent> getEvents() {
            return events;
        }
    }

    enum EventType {
        SUCCEEDED("succeeded"),
        WILL_RETRY("failed, will retry"),
        NOT_RETRYABLE("failed, not retryable"),
        NO_ATTEMPTS_LEFT("failed, no attempts left"),
        INTERRUPTED("Retry interrupted"),
        TIMED_OUT("Retry timed out");

        private final String text;

        EventType(String text) {
            this.text = text;
        }
    }

    record Event(Level level, EventType type, int attempt, int maxAttempts, Class<?> exceptionClass, String retryName) {

        private static final Pattern ATTEMPT = Pattern.compile("(\\d+)/(\\d+)");
        private static final Pattern EXCEPTION = Pattern.compile(": ([a-zA-Z0-9._$]+): ");

        static Event from(ILoggingEvent event) {
            String message = event.getFormattedMessage();
            EventType type = Arrays.stream(EventType.values())
                    .filter(candidate -> message.contains(candidate.text))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("Unexpected log message: " + message));

            Matcher attempt = ATTEMPT.matcher(message);
            Assertions.assertTrue(attempt.find(), message);
            Matcher exception = EXCEPTION.matcher(message);

            return new Event(
                    event.getLevel(),
                    type,
                    Integer.parseInt(attempt.group(1)),
                    Integer.parseInt(attempt.group(2)),
                    exception.find() ? RetryUtils.convertToThrowableClass(exception.group(1)) : null,
                    message.substring(message.lastIndexOf(' ') + 1));
        }
    }
}
