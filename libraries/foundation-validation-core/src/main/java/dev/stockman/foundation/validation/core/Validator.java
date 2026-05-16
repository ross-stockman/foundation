package dev.stockman.foundation.validation.core;

/**
 * Core interface for validating objects.
 */
public interface Validator {
    
    /**
     * Validates the given object.
     *
     * @param target the object to validate
     * @return the result of the validation
     */
    ValidationResult validate(Object target);
}
