package dev.stockman.foundation.json.core;

/**
 * Interface for JSON serialization and deserialization with type safety.
 */
public interface TypedJsonHelper<T> {
    T fromJson(String json);
}
