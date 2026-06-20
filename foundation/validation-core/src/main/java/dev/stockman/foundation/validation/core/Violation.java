package dev.stockman.foundation.validation.core;

/**
 * Represents a single violation found during validation.
 */
public record Violation(String property, String message, Object value) {
}
