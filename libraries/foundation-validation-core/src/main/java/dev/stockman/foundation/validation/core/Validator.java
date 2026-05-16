package dev.stockman.foundation.validation.core;

/**
 * Core interface for validating objects.
 *
 * @param <T> the type of object to validate
 */
public interface Validator<T> {
    
    /**
     * Validates the given object.
     *
     * @param target the object to validate
     * @return the result of the validation
     */
    ValidationResult validate(T target);
}
