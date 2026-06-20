package dev.stockman.foundation.validation.core;

import java.util.Collection;
import java.util.List;

/**
 * Result of a validation process.
 */
public record ValidationResult(boolean isValid, Collection<Violation> violations) {

    public static ValidationResult valid() {
        return new ValidationResult(true, List.of());
    }

    public static ValidationResult invalid(Collection<Violation> violations) {
        return new ValidationResult(false, violations);
    }
}
