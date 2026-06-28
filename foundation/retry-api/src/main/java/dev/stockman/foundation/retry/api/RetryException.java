package dev.stockman.foundation.retry.api;

/**
 * Represents an exception that occurs during a retry operation. Wraps the original exception.
 */
public class RetryException extends RuntimeException {
    RetryException(Throwable cause) {
        super(cause);
    }
}
