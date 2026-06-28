package dev.stockman.foundation.retry.spring;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.retry.RetryListener;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.resilience.retry.MethodRetryPredicate;
import org.springframework.util.backoff.BackOff;
import org.springframework.util.backoff.ExponentialBackOff;

import java.time.Duration;
import java.util.List;

@Configuration
public class RetryConfiguration {

    @Bean
    public RetryTemplate retryTemplate(
            @Value("${retry.retryableExceptions}") List<String> retryableExceptions,
            @Value("${retry.nonRetryableExceptions}") List<String> nonRetryableExceptions,
            @Value("${retry.initialInterval:100}") int initialInterval,
            @Value("${retry.maxInterval:5000}") int maxInterval,
            @Value("${retry.multiplier:2}") int multiplier,
            @Value("${retry.maxRetries:10}") int maxRetries,
            @Value("${retry.jitter:10}") int jitter
    ) {
        return new RetryFactory(
                RetryUtils.throwableList(retryableExceptions),
                RetryUtils.throwableList(nonRetryableExceptions),
                initialInterval,
                maxInterval,
                multiplier,
                maxRetries,
                jitter
        ).create();
    }
}
