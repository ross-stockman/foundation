package dev.stockman.foundation.retry.spring;

import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;

import java.time.Duration;
import java.util.List;

/**
 * Factory for creating {@link RetryTemplate} instances.
 */
public class RetryFactory {

    private final List<Class<? extends Throwable>> retryableExceptions;
    private final List<Class<? extends Throwable>> nonRetryableExceptions;
    private final int initialInterval;
    private final int maxInterval;
    private final int multiplier;
    private final int maxRetries;
    private final int jitter;

    /**
     * Creates a new RetryFactory instance.
     * @param retryableExceptions
     * @param nonRetryableExceptions
     * @param initialInterval
     * @param maxInterval
     * @param multiplier
     * @param maxRetries
     * @param jitter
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
