# Foundation Retry Spring

Implementation of the `retry-api` module using the core retry support in Spring Framework 7.

`RetryConfiguration` provides a ready-to-use `RetryTemplate` bean. It works without any configuration, and each default can be overridden with a property.

## Usage

Import the configuration and wrap the template in a `SpringRetryTemplateAdapter`:

```java
import dev.stockman.foundation.retry.api.Retry;
import dev.stockman.foundation.retry.spring.RetryConfiguration;
import dev.stockman.foundation.retry.spring.SpringRetryTemplateAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.retry.RetryTemplate;

@Configuration
@Import(RetryConfiguration.class)
class AppConfig {

    @Bean
    Retry retry(RetryTemplate retryTemplate) {
        return new SpringRetryTemplateAdapter(retryTemplate);
    }
}
```

Then use it to run an operation:

```java
String result = retry.named("fetchData")
        .call(() -> client.fetchData())
        .fallback(exception -> "default value");
```

To get the same default template without a Spring context, use `new RetryFactory().create()`. Properties are not read in this case.

For programmatic customization, use the factory builder. Unspecified settings retain their defaults:

```java
RetryTemplate template = RetryFactory.builder()
        .maxRetries(5)
        .retryableExceptions(List.of(IOException.class))
        .build();
```

## Defaults and overrides

All properties are optional. Set only the ones you want to change.

| Property | Default | Description |
|---|---|---|
| `retry.maxRetries` | `3` | Retries after the first attempt, so `3` means up to 4 attempts in total |
| `retry.initialInterval` | `100` | Delay before the first retry, in milliseconds |
| `retry.multiplier` | `2` | Whole number the delay is multiplied by after each retry |
| `retry.maxInterval` | `5000` | Maximum delay between attempts, in milliseconds |
| `retry.jitter` | `10` | Random variation applied to each delay, in milliseconds |
| `retry.timeout` | `300000` | Time limit for all attempts and the delays between them, in milliseconds (5 minutes). `0` means no limit |
| `retry.retryableExceptions` | empty | Exceptions to retry. Empty means every exception |
| `retry.nonRetryableExceptions` | empty | Exceptions never to retry. Empty means none |
| `retry.traverseCauses` | `true` | Whether the two exception properties also match nested causes, or only the thrown exception |

For example, in your application's `application.yaml`:

```yaml
retry:
  maxRetries: 5
  nonRetryableExceptions: java.lang.IllegalArgumentException,java.lang.IllegalStateException
```

Write the property names exactly as shown. A misspelled name is ignored and the default is used.

### Timeout

The timeout limits how long retrying can go on. It is measured from the start of the first attempt and checked before each retry. If the limit has passed, or the next delay would pass it, retrying stops and the last exception is thrown.

It does not stop an attempt that is already running, so set timeouts on the operation itself too, such as an HTTP client's read timeout. If a single attempt can take longer than 5 minutes, raise `retry.timeout` or it will not be retried.

### Exceptions

By default the template follows Spring's own behavior and retries every exception, including errors such as `OutOfMemoryError`.

- List exceptions as fully qualified class names separated by commas. A YAML list (`- item`) is not supported.
- Once `retry.retryableExceptions` is set, only those types and their subclasses are retried.
- If an exception matches both properties, it is not retried.
- A class name that cannot be found, or is not a `Throwable`, stops the application from starting.

### Matching nested causes

By default, as in Spring, the exception properties are matched against the thrown exception and all of its nested causes. Set `retry.traverseCauses` to `false` to match only the thrown exception:

```yaml
retry:
  traverseCauses: false
  retryableExceptions: java.io.IOException
```

| Setting | Thrown exception | `true` (default) | `false` |
|---|---|---|---|
| `IOException` is retryable | `IllegalStateException` caused by `IOException` | retried | not retried |
| `IllegalStateException` is non-retryable | `RuntimeException` caused by `IllegalStateException` | not retried | retried |

With `false`, an exception that a library wraps in its own type is only matched if you list the wrapper type. This setting has no effect when both exception properties are empty, because every exception is retried.
