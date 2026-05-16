package dev.stockman.foundation.validation.core;

public record Violation(String property, String message, Object value) {
}
