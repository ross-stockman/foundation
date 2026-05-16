package dev.stockman.foundation.json.core;

/**
 * Custom exception for JSON processing errors.
 */
public class JsonProcessingException extends RuntimeException {
    public JsonProcessingException(String message) {
        super(message);
    }
    public JsonProcessingException(Throwable cause) {
        super(cause);
    }
    public JsonProcessingException(String message, Throwable cause) {
        super(message, cause);
    }
}
