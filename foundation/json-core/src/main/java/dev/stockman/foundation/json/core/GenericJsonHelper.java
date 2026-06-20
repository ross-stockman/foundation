package dev.stockman.foundation.json.core;

/**
 * Interface for JSON serialization and deserialization with any type.
 */
public interface GenericJsonHelper {
    String toJson(Object object);
    <T> T fromJson(String json, Class<T> clazz);
}
