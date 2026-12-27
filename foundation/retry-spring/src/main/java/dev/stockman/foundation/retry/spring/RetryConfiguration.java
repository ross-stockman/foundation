package dev.stockman.foundation.retry.spring;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * Provides a default {@link RetryTemplate}. Each default can be overridden with a {@code retry.*} property.
 * Unless overridden, every exception type is retried, which is also Spring's default.
 */
@Configuration
public class RetryConfiguration {

    // The exception lists are arrays because Spring only splits a comma-separated value into a
    // List when a ConversionService is present. Arrays work with or without Spring Boot.
    @Bean
    public RetryTemplate retryTemplate(
            @Value("${retry.retryableExceptions:}") String[] retryableExceptions,
            @Value("${retry.nonRetryableExceptions:}") String[] nonRetryableExceptions,
            @Value("${retry.initialInterval:" + RetryFactory.DEFAULT_INITIAL_INTERVAL + "}") int initialInterval,
            @Value("${retry.maxInterval:" + RetryFactory.DEFAULT_MAX_INTERVAL + "}") int maxInterval,
            @Value("${retry.multiplier:" + RetryFactory.DEFAULT_MULTIPLIER + "}") int multiplier,
            @Value("${retry.maxRetries:" + RetryFactory.DEFAULT_MAX_RETRIES + "}") int maxRetries,
            @Value("${retry.jitter:" + RetryFactory.DEFAULT_JITTER + "}") int jitter,
            @Value("${retry.timeout:" + RetryFactory.DEFAULT_TIMEOUT + "}") int timeout,
            @Value("${retry.traverseCauses:" + RetryFactory.DEFAULT_TRAVERSE_CAUSES + "}") boolean traverseCauses
    ) {
        return new RetryFactory(
                RetryUtils.throwableList(List.of(StringUtils.trimArrayElements(retryableExceptions))),
                RetryUtils.throwableList(List.of(StringUtils.trimArrayElements(nonRetryableExceptions))),
                initialInterval,
                maxInterval,
                multiplier,
                maxRetries,
                jitter,
                timeout,
                traverseCauses
        ).create();
    }
}
