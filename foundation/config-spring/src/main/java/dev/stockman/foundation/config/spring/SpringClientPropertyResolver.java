package dev.stockman.foundation.config.spring;

import dev.stockman.foundation.config.core.ClientPropertyResolver;
import org.jspecify.annotations.NonNull;
import org.springframework.core.env.Environment;

import java.util.Objects;
import java.util.Optional;

/**
 * Implementation of {@link ClientPropertyResolver} that leverages Spring's {@link Environment}.
 */
public abstract class SpringClientPropertyResolver implements ClientPropertyResolver {

    private final Environment environment;

    /**
     * Creates a resolver with a custom prefix and {@link Environment}.
     *
     * @param environment the Spring environment
     */
    protected SpringClientPropertyResolver(Environment environment) {
        this.environment = Objects.requireNonNull(environment, "environment cannot be null");
    }

    @Override
    public Optional<String> resolve(String clientId, String propertyName) {
        if (clientId == null || propertyName == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(environment.getProperty(resolveKey(clientId, propertyName)));
    }

    /**
     * Resolves the key for the given client and property name.
     * @param clientId the client ID
     * @param propertyName the property name
     * @return the resolved key
     */
    protected abstract String resolveKey(@NonNull String clientId, @NonNull String propertyName);
}
