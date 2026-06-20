# Foundation Test Utils

Common utilities for unit and integration tests.

## CamelCaseToSentences

A JUnit 5 `DisplayNameGenerator` that converts camelCase method names into human-readable sentences.

### Usage

The recommended way to use this is via the `@CamelCaseDisplayNameGenerator` annotation on your test class:

```java
import dev.stockman.foundation.test.utils.CamelCaseDisplayNameGenerator;
import org.junit.jupiter.api.Test;

@CamelCaseDisplayNameGenerator
class MyTest {

    @Test
    void itShouldDoSomething() {
        // Display name will be: "It Should Do Something"
    }
}
```

Alternatively, you can use the standard JUnit 5 `@DisplayNameGeneration` annotation:

```java
import dev.stockman.foundation.test.utils.CamelCaseToSentences;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.Test;

@DisplayNameGeneration(CamelCaseToSentences.class)
class MyTest {
    // ...
}
```
