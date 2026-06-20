package dev.stockman.foundation.test.utils;

import org.junit.jupiter.api.DisplayNameGeneration;
import java.lang.annotation.*;

/**
 * Composed annotation that applies the {@link CamelCaseToSentences} display name generator.
 */
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Inherited
@DisplayNameGeneration(CamelCaseToSentences.class)
public @interface CamelCaseDisplayNameGenerator {
}
