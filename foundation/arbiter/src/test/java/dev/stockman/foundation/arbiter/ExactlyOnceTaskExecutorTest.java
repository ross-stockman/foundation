package dev.stockman.foundation.arbiter;

import dev.stockman.foundation.retry.api.Retry;
import dev.stockman.foundation.retry.spring.RetryConfiguration;
import dev.stockman.foundation.retry.spring.SpringRetryTemplateAdapter;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

@SpringJUnitConfig(classes = RetryConfiguration.class)
@TestPropertySource(properties = {
        "retry.maxAttempts=2",
        "retry.initialInterval=50",
        "retry.multiplier=2",
        "retry.maxInterval=1000",
        "retry.jitter=10",
        "retry.retryableExceptions=java.lang.RuntimeException",
        "retry.nonRetryableExceptions=java.lang.IllegalArgumentException"
})
@DisplayName("Exactly Once Task Executor Tests")
public class ExactlyOnceTaskExecutorTest {

    @Autowired
    private RetryTemplate retryTemplate;

    @Nested
    @DisplayName("Retryable Value Output")
    class RetryableValueOutput {

        @Test
        @DisplayName("It should return empty result and existing status when task was already completed")
        void testTaskAlreadyCompleted() throws Throwable {
            Retry.RetrySpec retrySpec = new SpringRetryTemplateAdapter(retryTemplate).named("testTaskAlreadyCompleted");

            List<Integer> list = new ArrayList<>(List.of(1));

            Supplier<String> taskToExecute = () -> "Executed task";
            Supplier<List<Integer>> fetchStatus = () -> list;
            Function<List<Integer>, Boolean> checkState = s -> s.size() == 1;
            Consumer<List<Integer>> updateState = s -> s.add(1);

            var result = ExactlyOnceTaskExecutor.run(retrySpec, taskToExecute, fetchStatus, checkState, updateState);

            Assertions.assertEquals(1, result.status().size());
            Assertions.assertTrue(result.result().isEmpty());
        }

        @Test
        @DisplayName("It should skip task execution when state update succeeds but throws exception")
        void testTaskNotCompletedThenSkip() throws Throwable {
            Retry.RetrySpec retrySpec = new SpringRetryTemplateAdapter(retryTemplate).named("testTaskNotCompletedThenSkip");

            List<Integer> list = new ArrayList<>(List.of(1));

            Supplier<String> taskToExecute = () -> "Executed task";
            Supplier<List<Integer>> fetchStatus = () -> list;
            Function<List<Integer>, Boolean> checkState = s -> s.size() == 2;
            Consumer<List<Integer>> updateState = s -> {
                s.add(1);
                throw new RuntimeException("Optimistic locking failed");
            };

            var result = ExactlyOnceTaskExecutor.run(retrySpec, taskToExecute, fetchStatus, checkState, updateState);

            Assertions.assertEquals(2, result.status().size());
            Assertions.assertTrue(result.result().isEmpty());
        }

        @Test
        @DisplayName("It should execute the task and return result when it is not yet completed")
        void testTaskNotCompletedThenExecute() throws Throwable {
            Retry.RetrySpec retrySpec = new SpringRetryTemplateAdapter(retryTemplate).named("testTaskNotCompletedThenExecute");

            List<Integer> list = new ArrayList<>(List.of(1));

            Supplier<String> taskToExecute = () -> "Executed task";
            Supplier<List<Integer>> fetchStatus = () -> list;
            Function<List<Integer>, Boolean> checkState = s -> s.size() == 2;
            Consumer<List<Integer>> updateState = s -> {
                s.add(1);
            };

            var result = ExactlyOnceTaskExecutor.run(retrySpec, taskToExecute, fetchStatus, checkState, updateState);

            Assertions.assertEquals(2, result.status().size());
            Assertions.assertEquals("Executed task", result.result().get());
        }

        @Test
        @DisplayName("It should execute the task exactly once even with multiple calls")
        void testTaskExecutesOnlyOnce() throws Throwable {
            Retry.RetrySpec retrySpec = new SpringRetryTemplateAdapter(retryTemplate).named("testTaskNotCompletedThenExecute");

            List<Integer> list = new ArrayList<>(List.of(1));
            interface Foobar {
                String foobar();
            }
            Foobar foobar = Mockito.mock(Foobar.class);
            Mockito.when(foobar.foobar()).thenReturn("Executed task");

            Supplier<String> taskToExecute = foobar::foobar;
            Supplier<List<Integer>> fetchStatus = () -> list;
            Function<List<Integer>, Boolean> checkState = s -> s.size() > 1;
            Consumer<List<Integer>> updateState = s -> {
                if (s.size() > 1) {
                    throw new RuntimeException("Precondition failed");
                }
                s.add(1);
            };

            for (int i = 0; i < 5; i++) {
                ExactlyOnceTaskExecutor.run(retrySpec, taskToExecute, fetchStatus, checkState, updateState);
            }

            Mockito.verify(foobar, Mockito.times(1)).foobar();

        }

    }

    @Nested
    @DisplayName("Retryable Void Output")
    class RetryableVoidOutput {
        @Test
        @DisplayName("It should return status when task was already completed")
        void testTaskAlreadyCompleted() throws Throwable {
            Retry.RetrySpec retrySpec = new SpringRetryTemplateAdapter(retryTemplate).named("testTaskAlreadyCompleted");

            List<Integer> list = new ArrayList<>(List.of(1));

            Runnable taskToExecute = () -> {};
            Supplier<List<Integer>> fetchStatus = () -> list;
            Function<List<Integer>, Boolean> checkState = s -> s.size() == 1;
            Consumer<List<Integer>> updateState = s -> s.add(1);

            var result = ExactlyOnceTaskExecutor.run(retrySpec, taskToExecute, fetchStatus, checkState, updateState);

            Assertions.assertEquals(1, result.size());
        }

        @Test
        @DisplayName("It should skip task execution when state update succeeds but throws exception")
        void testTaskNotCompletedThenSkip() throws Throwable {
            Retry.RetrySpec retrySpec = new SpringRetryTemplateAdapter(retryTemplate).named("testTaskNotCompletedThenSkip");

            List<Integer> list = new ArrayList<>(List.of(1));

            Runnable taskToExecute = () -> {};
            Supplier<List<Integer>> fetchStatus = () -> list;
            Function<List<Integer>, Boolean> checkState = s -> s.size() == 2;
            Consumer<List<Integer>> updateState = s -> {
                s.add(1);
                throw new RuntimeException("Optimistic locking failed");
            };

            var result = ExactlyOnceTaskExecutor.run(retrySpec, taskToExecute, fetchStatus, checkState, updateState);

            Assertions.assertEquals(2, result.size());
        }

        @Test
        @DisplayName("It should execute the task when it is not yet completed")
        void testTaskNotCompletedThenExecute() throws Throwable {
            Retry.RetrySpec retrySpec = new SpringRetryTemplateAdapter(retryTemplate).named("testTaskNotCompletedThenExecute");

            List<Integer> list = new ArrayList<>(List.of(1));

            Runnable taskToExecute = () -> {};
            Supplier<List<Integer>> fetchStatus = () -> list;
            Function<List<Integer>, Boolean> checkState = s -> s.size() == 2;
            Consumer<List<Integer>> updateState = s -> {
                s.add(1);
            };

            var result = ExactlyOnceTaskExecutor.run(retrySpec, taskToExecute, fetchStatus, checkState, updateState);

            Assertions.assertEquals(2, result.size());
        }

        @Test
        @DisplayName("It should execute the task exactly once even with multiple calls")
        void testTaskExecutesOnlyOnce() throws Throwable {
            Retry.RetrySpec retrySpec = new SpringRetryTemplateAdapter(retryTemplate).named("testTaskNotCompletedThenExecute");

            List<Integer> list = new ArrayList<>(List.of(1));
            interface Foobar {
                void foobar();
            }
            Foobar foobar = Mockito.mock(Foobar.class);

            Runnable taskToExecute = foobar::foobar;
            Supplier<List<Integer>> fetchStatus = () -> list;
            Function<List<Integer>, Boolean> checkState = s -> s.size() > 1;
            Consumer<List<Integer>> updateState = s -> {
                if (s.size() > 1) {
                    throw new RuntimeException("Precondition failed");
                }
                s.add(1);
            };

            for (int i = 0; i < 5; i++) {
                ExactlyOnceTaskExecutor.run(retrySpec, taskToExecute, fetchStatus, checkState, updateState);
            }

            Mockito.verify(foobar, Mockito.times(1)).foobar();

        }
    }
}