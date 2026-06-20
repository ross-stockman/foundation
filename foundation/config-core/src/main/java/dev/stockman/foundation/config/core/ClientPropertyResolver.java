package dev.stockman.foundation.config.core;

import java.util.Optional;

/**
 * Interface for resolving client-specific configuration properties.
 */
public interface ClientPropertyResolver {

    /**
     * Resolves a property for a specific client.
     *
     * @param clientId     the unique identifier for the client (e.g. "2541")
     * @param propertyName the name of the property (e.g. "feature.flag.enabled", "api.url", "db.host")
     * @return an Optional containing the value, or empty if not found
     */
    Optional<String> resolve(String clientId, String propertyName);
}
