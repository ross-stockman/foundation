package dev.stockman.foundation.config.core;

import java.util.Optional;

/**
 * Interface for resolving client-specific configuration properties.
 *
 * @param <T> the type of the configuration property
 */
public interface ClientConfigResolver<T> {
    /**
     * Resolves a client-specific configuration property.
     *
     * @param clientId the unique identifier for the client
     * @return an Optional containing the value, or empty if not found
     */
    Optional<T> resolve(String clientId);
}
