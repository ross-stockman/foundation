package dev.stockman.foundation.jwt;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.*;

/**
 * JWT is a class that represents a JSON Web Token (JWT).
 */
public final class JWT {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final String headerJson;
    private final String payloadJson;
    private final JsonNode header;
    private final JsonNode claims;

    private JWT(
            String headerJson,
            String payloadJson,
            JsonNode header,
            JsonNode claims
    ) {
        this.headerJson = headerJson;
        this.payloadJson = payloadJson;
        this.header = header;
        this.claims = claims;
    }

    /**
     * Decodes a JWT token into a JWT object.
     * @param token the JWT token to decode
     * @return the decoded JWT object
     */
    public static JWT decode(String token) {
        Objects.requireNonNull(token, "token must not be null");

        String[] parts = token.split("\\.", -1);

        if (parts.length != 3) {
            throw new IllegalArgumentException("JWT must contain exactly 3 parts");
        }

        Base64.Decoder decoder = Base64.getUrlDecoder();

        String headerJson = new String(decoder.decode(parts[0]), StandardCharsets.UTF_8);
        String payloadJson = new String(decoder.decode(parts[1]), StandardCharsets.UTF_8);

        return new JWT(
                headerJson,
                payloadJson,
                parseJsonObject(headerJson),
                parseJsonObject(payloadJson)
        );
    }

    public String getHeaderJson() {
        return headerJson;
    }

    public String getPayloadJson() {
        return payloadJson;
    }

    public Optional<String> getClaimJson(String name) {
        return getClaimNode(name).map(JsonNode::toString);
    }

    public List<String> getClaimNames() {

        List<String> names = new ArrayList<>(claims.propertyNames());

        return List.copyOf(names);
    }

    private Optional<JsonNode> getClaimNode(String name) {
        Objects.requireNonNull(name, "name must not be null");

        JsonNode value = claims.get(name);

        if (value == null || value.isNull() || value.isMissingNode()) {
            return Optional.empty();
        }

        return Optional.of(value);
    }

    public Optional<String> getStringClaim(String name) {
        return getClaimNode(name)
                .filter(JsonNode::isString)
                .map(JsonNode::asString);
    }

    public Optional<Long> getLongClaim(String name) {
        return getClaimNode(name)
                .filter(JsonNode::isIntegralNumber)
                .map(JsonNode::asLong);
    }

    public Optional<Integer> getIntegerClaim(String name) {
        return getClaimNode(name)
                .filter(JsonNode::isInt)
                .map(JsonNode::asInt);
    }

    public Optional<Boolean> getBooleanClaim(String name) {
        return getClaimNode(name)
                .filter(JsonNode::isBoolean)
                .map(JsonNode::asBoolean);
    }

    public Optional<Instant> getTimestampClaim(String name) {
        return getClaimNode(name).flatMap(JWT::toInstant);
    }

    public List<String> getStringListClaim(String name) {
        return getClaimNode(name)
                .filter(JsonNode::isArray)
                .map(JWT::toStringList)
                .orElseGet(List::of);
    }

    public Optional<String> getIssuer() {
        return getStringClaim("iss");
    }

    public Optional<String> getSubject() {
        return getStringClaim("sub");
    }

    public Optional<String> getJwtId() {
        return getStringClaim("jti");
    }

    public Optional<String> getType() {
        return getHeaderStringClaim("typ");
    }

    public Optional<String> getAlgorithm() {
        return getHeaderStringClaim("alg");
    }

    public Optional<Instant> getIssuedAt() {
        return getTimestampClaim("iat");
    }

    public Optional<Instant> getExpiration() {
        return getTimestampClaim("exp");
    }

    public Optional<Instant> getNotBefore() {
        return getTimestampClaim("nbf");
    }

    public List<String> getAudience() {
        return getClaimNode("aud")
                .map(JWT::toStringOrStringList)
                .orElseGet(List::of);
    }

    public List<String> getRoles() {
        return getStringListClaim("roles");
    }

    public List<String> getRoles(String claimName) {
        return getStringListClaim(claimName);
    }

    public List<String> getGroups() {
        return getStringListClaim("groups");
    }

    public boolean isExpired() {
        return isExpired(Clock.systemUTC());
    }

    public boolean isExpired(Clock clock) {
        Objects.requireNonNull(clock, "clock must not be null");

        return getExpiration()
                .map(expiration -> !expiration.isAfter(clock.instant()))
                .orElse(false);
    }

    public boolean isNotExpired() {
        return !isExpired();
    }

    public boolean isNotExpired(Clock clock) {
        return !isExpired(clock);
    }

    public boolean isActive() {
        return isActive(Clock.systemUTC());
    }

    public boolean isActive(Clock clock) {
        Objects.requireNonNull(clock, "clock must not be null");

        Instant now = clock.instant();

        boolean hasStarted = getNotBefore()
                .map(notBefore -> !notBefore.isAfter(now))
                .orElse(true);

        return hasStarted && !isExpired(clock);
    }

    private Optional<String> getHeaderStringClaim(String name) {
        Objects.requireNonNull(name, "name must not be null");

        JsonNode value = header.get(name);

        if (value == null || value.isNull() || value.isMissingNode() || !value.isString()) {
            return Optional.empty();
        }

        return Optional.of(value.asString());
    }

    @Override
    public String toString() {
        return "JWT{" +
                "algorithm=" + getAlgorithm().orElse(null) +
                ", type=" + getType().orElse(null) +
                ", issuer=" + getIssuer().orElse(null) +
                ", subject=" + getSubject().orElse(null) +
                ", audience=" + getAudience() +
                ", issuedAt=" + getIssuedAt().orElse(null) +
                ", expiresAt=" + getExpiration().orElse(null) +
                ", claimNames=" + getClaimNames() +
                '}';
    }

    private static JsonNode parseJsonObject(String json) {
        try {
            JsonNode node = OBJECT_MAPPER.readTree(json);

            if (!node.isObject()) {
                throw new IllegalArgumentException("JWT part must be a JSON object");
            }

            return node;
        } catch (IllegalArgumentException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalArgumentException("JWT part is not a valid JSON object", exception);
        }
    }

    private static Optional<Instant> toInstant(JsonNode value) {
        if (value == null || value.isNull() || value.isMissingNode()) {
            return Optional.empty();
        }

        if (value.isIntegralNumber()) {
            return Optional.of(Instant.ofEpochSecond(value.asLong()));
        }

        if (value.isString()) {
            try {
                return Optional.of(Instant.ofEpochSecond(Long.parseLong(value.asString())));
            } catch (NumberFormatException ignored) {
                return Optional.empty();
            }
        }

        return Optional.empty();
    }

    private static List<String> toStringList(JsonNode values) {
        List<String> strings = new ArrayList<>();

        values.forEach(value -> {
            if (value.isString()) {
                strings.add(value.asString());
            }
        });

        return List.copyOf(strings);
    }

    private static List<String> toStringOrStringList(JsonNode value) {
        if (value.isString()) {
            return List.of(value.asString());
        }

        if (value.isArray()) {
            return toStringList(value);
        }

        return List.of();
    }
}