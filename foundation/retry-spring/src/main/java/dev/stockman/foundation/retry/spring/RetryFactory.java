package dev.stockman.foundation.retry.spring;

import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;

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

    private final List<Class<? extends Throwable>> retryableExceptions;
    private final List<Class<? extends Throwable>> nonRetryableExceptions;
    private final int initialInterval;
    private final int maxInterval;
    private final int multiplier;
    private final int maxRetries;
    private final int jitter;

    /**
     * Creates a factory that uses the default settings and retries every exception type.
     */
    public RetryFactory() {
        this(List.of(), List.of(), DEFAULT_INITIAL_INTERVAL, DEFAULT_MAX_INTERVAL, DEFAULT_MULTIPLIER, DEFAULT_MAX_RETRIES, DEFAULT_JITTER);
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
     */
    public RetryFactory(List<Class<? extends Throwable>> retryableExceptions, List<Class<? extends Throwable>> nonRetryableExceptions, int initialInterval, int maxInterval, int multiplier, int maxRetries, int jitter) {
        this.retryableExceptions = retryableExceptions;
        this.nonRetryableExceptions = nonRetryableExceptions;
        this.initialInterval = initialInterval;
        this.maxInterval = maxInterval;
        this.multiplier = multiplier;
        this.maxRetries = maxRetries;
        this.jitter = jitter;
    }

    /**
     * Creates a new RetryTemplate instance.
     * @return a new RetryTemplate instance
     */
    public RetryTemplate create() {
        var retryTemplate = new RetryTemplate();
        retryTemplate.setRetryPolicy(RetryPolicy.builder()
                .includes(retryableExceptions)
                .excludes(nonRetryableExceptions)
                .delay(Duration.ofMillis(initialInterval))
                .maxDelay(Duration.ofMillis(maxInterval))
                .multiplier(multiplier)
                .maxRetries(maxRetries)
                .jitter(Duration.ofMillis(jitter))
                .build());
        retryTemplate.setRetryListener(new RetryLoggerListener(maxRetries));
        return retryTemplate;
    }

}
