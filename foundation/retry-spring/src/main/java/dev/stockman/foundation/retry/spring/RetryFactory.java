package dev.stockman.foundation.retry.spring;

import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.util.ExceptionTypeFilter;

import java.time.Duration;
import java.util.List;

/**
 * Factory for creating {@link RetryTemplate} instances.
 */
public class RetryFactory {

    /** Default delay before the first retry, in milliseconds. */
    public static final int DEFAULT_INITIAL_INTERVAL = 100;
    /** Default maximum delay between attempts, in milliseconds. */
    public static final int DEFAULT_MAX_INTERVAL = 5000;
    /** Default multiplier applied to the delay after each retry. */
    public static final int DEFAULT_MULTIPLIER = 2;
    /** Default number of retries after the initial attempt. */
    public static final int DEFAULT_MAX_RETRIES = 3;
    /** Default random variation applied to each delay, in milliseconds. */
    public static final int DEFAULT_JITTER = 10;
    /**
     * Default time limit for all attempts and the delays between them, in milliseconds (5 minutes).
     * It is checked between attempts, so it never stops an attempt that is already running.
     */
    public static final int DEFAULT_TIMEOUT = 300_000;
    /** Default for whether nested causes are matched as well as the thrown exception. Same as Spring's default. */
    public static final boolean DEFAULT_TRAVERSE_CAUSES = true;

    private final List<Class<? extends Throwable>> retryableExceptions;
    private final List<Class<? extends Throwable>> nonRetryableExceptions;
    private final int initialInterval;
    private final int maxInterval;
    private final int multiplier;
    private final int maxRetries;
    private final int jitter;
    private final int timeout;
    private final boolean traverseCauses;

    /**
     * Creates a factory that uses the default settings and retries every exception type.
     */
    public RetryFactory() {
        this(List.of(), List.of(), DEFAULT_INITIAL_INTERVAL, DEFAULT_MAX_INTERVAL, DEFAULT_MULTIPLIER, DEFAULT_MAX_RETRIES, DEFAULT_JITTER);
    }

    /**
     * Creates a factory with custom settings that uses the default timeout and also matches nested causes.
     * See {@link #RetryFactory(List, List, int, int, int, int, int, int, boolean)} for the parameters.
     */
    public RetryFactory(List<Class<? extends Throwable>> retryableExceptions, List<Class<? extends Throwable>> nonRetryableExceptions, int initialInterval, int maxInterval, int multiplier, int maxRetries, int jitter) {
        this(retryableExceptions, nonRetryableExceptions, initialInterval, maxInterval, multiplier, maxRetries, jitter, DEFAULT_TIMEOUT, DEFAULT_TRAVERSE_CAUSES);
    }

    /**
     * Creates a factory with custom settings.
     * @param retryableExceptions exception types to retry; empty means every type
     * @param nonRetryableExceptions exception types never to retry; empty means none
     * @param initialInterval delay before the first retry, in milliseconds
     * @param maxInterval maximum delay between attempts, in milliseconds
     * @param multiplier multiplier applied to the delay after each retry
     * @param maxRetries number of retries after the initial attempt
     * @param jitter random variation applied to each delay, in milliseconds
     * @param timeout time limit for all attempts and the delays between them, in milliseconds; 0 means no limit
     * @param traverseCauses {@code true} to match the thrown exception and its nested causes,
     *                       {@code false} to match only the thrown exception
     */
    public RetryFactory(List<Class<? extends Throwable>> retryableExceptions, List<Class<? extends Throwable>> nonRetryableExceptions, int initialInterval, int maxInterval, int multiplier, int maxRetries, int jitter, int timeout, boolean traverseCauses) {
        this.retryableExceptions = retryableExceptions;
        this.nonRetryableExceptions = nonRetryableExceptions;
        this.initialInterval = initialInterval;
        this.maxInterval = maxInterval;
        this.multiplier = multiplier;
        this.maxRetries = maxRetries;
        this.jitter = jitter;
        this.timeout = timeout;
        this.traverseCauses = traverseCauses;
    }

    /** Returns a builder initialized with the factory defaults. */
    public static Builder builder() {
        return new Builder();
    }

    /** Builder for a retry template with selectively customized settings. Intervals and timeout are in milliseconds. */
    public static class Builder {
        private List<Class<? extends Throwable>> retryableExceptions = List.of();
        private List<Class<? extends Throwable>> nonRetryableExceptions = List.of();
        private int initialInterval = DEFAULT_INITIAL_INTERVAL;
        private int maxInterval = DEFAULT_MAX_INTERVAL;
        private int multiplier = DEFAULT_MULTIPLIER;
        private int maxRetries = DEFAULT_MAX_RETRIES;
        private int jitter = DEFAULT_JITTER;
        private int timeout = DEFAULT_TIMEOUT;
        private boolean traverseCauses = DEFAULT_TRAVERSE_CAUSES;

        public Builder retryableExceptions(List<Class<? extends Throwable>> retryableExceptions) {
            this.retryableExceptions = List.copyOf(retryableExceptions);
            return this;
        }

        public Builder nonRetryableExceptions(List<Class<? extends Throwable>> nonRetryableExceptions) {
            this.nonRetryableExceptions = List.copyOf(nonRetryableExceptions);
            return this;
        }

        public Builder initialInterval(int initialInterval) {
            this.initialInterval = initialInterval;
            return this;
        }

        public Builder maxInterval(int maxInterval) {
            this.maxInterval = maxInterval;
            return this;
        }

        public Builder multiplier(int multiplier) {
            this.multiplier = multiplier;
            return this;
        }

        public Builder maxRetries(int maxRetries) {
            this.maxRetries = maxRetries;
            return this;
        }

        public Builder jitter(int jitter) {
            this.jitter = jitter;
            return this;
        }

        public Builder timeout(int timeout) {
            this.timeout = timeout;
            return this;
        }

        public Builder traverseCauses(boolean traverseCauses) {
            this.traverseCauses = traverseCauses;
            return this;
        }

        public RetryTemplate build() {
            return new RetryFactory(retryableExceptions, nonRetryableExceptions, initialInterval, maxInterval,
                    multiplier, maxRetries, jitter, timeout, traverseCauses).create();
        }
    }

    /**
     * Creates a new RetryTemplate instance.
     * @return a new RetryTemplate instance
     */
    public RetryTemplate create() {
        var retryTemplate = new RetryTemplate();
        var policy = RetryPolicy.builder();
        if (traverseCauses) {
            policy.includes(retryableExceptions).excludes(nonRetryableExceptions);
        } else {
            // includes() and excludes() always match nested causes, so use a predicate instead.
            policy.predicate(new ExceptionTypeFilter(retryableExceptions, nonRetryableExceptions)::match);
        }
        retryTemplate.setRetryPolicy(policy
                .delay(Duration.ofMillis(initialInterval))
                .maxDelay(Duration.ofMillis(maxInterval))
                .multiplier(multiplier)
                .maxRetries(maxRetries)
                .jitter(Duration.ofMillis(jitter))
                .timeout(Duration.ofMillis(timeout))
                .build());
        retryTemplate.setRetryListener(new RetryLoggerListener(maxRetries));
        return retryTemplate;
    }

}
