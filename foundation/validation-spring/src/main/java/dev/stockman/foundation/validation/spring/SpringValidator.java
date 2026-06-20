package dev.stockman.foundation.validation.spring;

import dev.stockman.foundation.validation.core.ValidationResult;
import dev.stockman.foundation.validation.core.Validator;
import dev.stockman.foundation.validation.core.Violation;
import jakarta.validation.ConstraintViolation;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Spring implementation of the {@link Validator} interface using Bean Validation.
 */
public class SpringValidator implements Validator {

    private final jakarta.validation.Validator validator;

    public SpringValidator(jakarta.validation.Validator validator) {
        this.validator = validator;
    }

    @Override
    public ValidationResult validate(Object target) {
        if (target == null) {
            return ValidationResult.valid();
        }
        
        Set<ConstraintViolation<Object>> violations = validator.validate(target);
        if (violations.isEmpty()) {
            return ValidationResult.valid();
        }

        List<Violation> coreViolations = violations.stream()
                .map(v -> new Violation(v.getPropertyPath().toString(), v.getMessage(), v.getInvalidValue()))
                .toList();

        return ValidationResult.invalid(coreViolations);
    }
}
