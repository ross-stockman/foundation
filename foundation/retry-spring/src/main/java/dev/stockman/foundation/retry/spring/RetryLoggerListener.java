package dev.stockman.foundation.retry.spring;

import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.event.Level;
import org.springframework.core.retry.RetryException;
import org.springframework.core.retry.RetryListener;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryState;
import org.springframework.core.retry.Retryable;

/**
 * Logs the outcome of every attempt, including the first, and whether another attempt will follow.
 * <ul>
 *     <li>DEBUG: succeeded on the first attempt</li>
 *     <li>INFO: failed but will be retried, or succeeded after a retry</li>
 *     <li>WARN: failed with no further attempts</li>
 * </ul>
 */
class RetryLoggerListener implements RetryListener {

    private static final Logger log = LoggerFactory.getLogger(RetryLoggerListener.class);

    private final long maxAttempts;

    RetryLoggerListener(long maxRetries) {
        this.maxAttempts = maxRetries + 1;
    }

    @Override
    public void onRetryableExecution(@NonNull RetryPolicy retryPolicy, Retryable<?> retryable, RetryState retryState) {
        int attempt = retryState.getRetryCount() + 1;
        String name = retryable.getName();

        if (retryState.isSuccessful()) {
            log.atLevel(attempt == 1 ? Level.DEBUG : Level.INFO)
                    .log("Attempt {}/{} succeeded. -- {}", attempt, maxAttempts, name);
            return;
        }

        Throwable exception = retryState.getLastException();
        if (!retryPolicy.shouldRetry(exception)) {
            log.warn("Attempt {}/{} failed, not retryable: {} -- {}", attempt, maxAttempts, exception, name);
        } else if (attempt < maxAttempts) {
            log.info("Attempt {}/{} failed, will retry: {} -- {}", attempt, maxAttempts, exception, name);
        } else {
            log.warn("Attempt {}/{} failed, no attempts left: {} -- {}", attempt, maxAttempts, exception, name);
        }
    }

    @Override
    public void onRetryPolicyInterruption(@NonNull RetryPolicy retryPolicy, Retryable<?> retryable, RetryException exception) {
        log.warn("Retry interrupted after attempt {}/{}: {} -- {}",
                exception.getRetryCount() + 1, maxAttempts, exception.getCause(), retryable.getName());
    }

    @Override
    public void onRetryPolicyTimeout(@NonNull RetryPolicy retryPolicy, Retryable<?> retryable, RetryException exception) {
        log.warn("Retry timed out after attempt {}/{}: {} -- {}",
                exception.getRetryCount() + 1, maxAttempts, exception.getCause(), retryable.getName());
    }
}
