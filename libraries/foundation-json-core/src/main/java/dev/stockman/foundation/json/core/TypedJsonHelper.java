package dev.stockman.foundation.json.core;

/**
 * Interface for JSON serialization and deserialization with type safety.
 */
public interface TypedJsonHelper<T> {
    String toJson(T object);
    T fromJson(String json);
}
