package dev.stockman.foundation.jwt;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class JWTTest {

    private static final String dummyToken = "eyJ0eXAiOiJKV1QiLCJhbGciOiJIUzI1NiJ9.eyJpc3MiOiJPbmxpbmUgSldUIEJ1aWxkZXIiLCJpYXQiOjE3ODMwNzk4MTEsImV4cCI6MTgxNDYxNTgxMSwiYXVkIjoid3d3LmV4YW1wbGUuY29tIiwic3ViIjoianJvY2tldEBleGFtcGxlLmNvbSIsIkdpdmVuTmFtZSI6IkpvaG5ueSIsIlN1cm5hbWUiOiJSb2NrZXQiLCJFbWFpbCI6Impyb2NrZXRAZXhhbXBsZS5jb20iLCJSb2xlIjpbIk1hbmFnZXIiLCJQcm9qZWN0IEFkbWluaXN0cmF0b3IiXSwicHJlZmVycmVkLW5hbWUiOiJSb2NrZXQsIEpvaG5ueSIsIkdyb3VwIjpbIk1hbmFnZXIiLCJQcm9qZWN0IEFkbWluaXN0cmF0b3IiXX0.Fnj_4NtpagVFpJvqBTiTXl4QaI8fTwvqPNiObIgwYQU";
    private static final Instant issuedAt = Instant.ofEpochSecond(1783079811);
    private static final Instant expiresAt = Instant.ofEpochSecond(1814615811);

    @Test
    @DisplayName("It should decode the JWT header and payload JSON")
    void itShouldDecodeTheJwtHeaderAndPayloadJson() {
        JWT token = JWT.decode(dummyToken);

        assertThat(token.getHeaderJson())
                .isNotNull()
                .contains("\"typ\":\"JWT\"")
                .contains("\"alg\":\"HS256\"");

        assertThat(token.getPayloadJson())
                .isNotNull()
                .contains("\"iss\":\"Online JWT Builder\"");
    }

    @Test
    @DisplayName("It should return the claim names")
    void itShouldReturnTheClaimNames() {
        JWT token = JWT.decode(dummyToken);

        assertThat(token.getClaimNames())
                .contains(
                        "iss",
                        "iat",
                        "exp",
                        "aud",
                        "sub",
                        "GivenName",
                        "Surname",
                        "Email",
                        "Role",
                        "preferred-name",
                        "Group"
                );
    }

    @Test
    @DisplayName("It should return the standard string claims")
    void itShouldReturnTheStandardStringClaims() {
        JWT token = JWT.decode(dummyToken);

        assertThat(token.getIssuer()).contains("Online JWT Builder");
        assertThat(token.getSubject()).contains("jrocket@example.com");
        assertThat(token.getJwtId()).isEmpty();
    }

    @Test
    @DisplayName("It should return the standard header claims")
    void itShouldReturnTheStandardHeaderClaims() {
        JWT token = JWT.decode(dummyToken);

        assertThat(token.getType()).contains("JWT");
        assertThat(token.getAlgorithm()).contains("HS256");
    }

    @Test
    @DisplayName("It should return the standard timestamp claims")
    void itShouldReturnTheStandardTimestampClaims() {
        JWT token = JWT.decode(dummyToken);

        assertThat(token.getIssuedAt()).contains(issuedAt);
        assertThat(token.getExpiration()).contains(expiresAt);
        assertThat(token.getNotBefore()).isEmpty();
    }

    @Test
    @DisplayName("It should return the audience claim as a list when the audience is a string")
    void itShouldReturnTheAudienceClaimAsAListWhenTheAudienceIsAString() {
        JWT token = JWT.decode(dummyToken);

        assertThat(token.getAudience()).containsExactly("www.example.com");
    }

    @Test
    @DisplayName("It should return the audience claim as a list when the audience is an array")
    void itShouldReturnTheAudienceClaimAsAListWhenTheAudienceIsAnArray() {
        String tokenValue = createToken(
                """
                {"typ":"JWT","alg":"none"}
                """,
                """
                {"aud":["api://one","api://two"]}
                """
        );

        JWT token = JWT.decode(tokenValue);

        assertThat(token.getAudience()).containsExactly("api://one", "api://two");
    }

    @Test
    @DisplayName("It should return an empty audience list when the audience claim is missing")
    void itShouldReturnAnEmptyAudienceListWhenTheAudienceClaimIsMissing() {
        String tokenValue = createToken(
                """
                {"typ":"JWT","alg":"none"}
                """,
                """
                {"iss":"issuer"}
                """
        );

        JWT token = JWT.decode(tokenValue);

        assertThat(token.getAudience()).isEmpty();
    }

    @Test
    @DisplayName("It should return custom string claims by name")
    void itShouldReturnCustomStringClaimsByName() {
        JWT token = JWT.decode(dummyToken);

        assertThat(token.getStringClaim("GivenName")).contains("Johnny");
        assertThat(token.getStringClaim("Surname")).contains("Rocket");
        assertThat(token.getStringClaim("Email")).contains("jrocket@example.com");
    }

    @Test
    @DisplayName("It should return custom long claims by name")
    void itShouldReturnCustomLongClaimsByName() {
        String tokenValue = createToken(
                """
                {"typ":"JWT","alg":"none"}
                """,
                """
                {"customLong":123456789}
                """
        );

        JWT token = JWT.decode(tokenValue);

        assertThat(token.getLongClaim("customLong")).contains(123456789L);
    }

    @Test
    @DisplayName("It should return custom integer claims by name")
    void itShouldReturnCustomIntegerClaimsByName() {
        String tokenValue = createToken(
                """
                {"typ":"JWT","alg":"none"}
                """,
                """
                {"customInteger":42}
                """
        );

        JWT token = JWT.decode(tokenValue);

        assertThat(token.getIntegerClaim("customInteger")).contains(42);
    }

    @Test
    @DisplayName("It should return custom boolean claims by name")
    void itShouldReturnCustomBooleanClaimsByName() {
        String tokenValue = createToken(
                """
                {"typ":"JWT","alg":"none"}
                """,
                """
                {"admin":true}
                """
        );

        JWT token = JWT.decode(tokenValue);

        assertThat(token.getBooleanClaim("admin")).contains(true);
    }

    @Test
    @DisplayName("It should return custom timestamp claims by name")
    void itShouldReturnCustomTimestampClaimsByName() {
        String tokenValue = createToken(
                """
                {"typ":"JWT","alg":"none"}
                """,
                """
                {"customTimestamp":1783079811}
                """
        );

        JWT token = JWT.decode(tokenValue);

        assertThat(token.getTimestampClaim("customTimestamp")).contains(issuedAt);
    }

    @Test
    @DisplayName("It should return custom timestamp claims when encoded as strings")
    void itShouldReturnCustomTimestampClaimsWhenEncodedAsStrings() {
        String tokenValue = createToken(
                """
                {"typ":"JWT","alg":"none"}
                """,
                """
                {"customTimestamp":"1783079811"}
                """
        );

        JWT token = JWT.decode(tokenValue);

        assertThat(token.getTimestampClaim("customTimestamp")).contains(issuedAt);
    }

    @Test
    @DisplayName("It should return empty when a timestamp claim string is not numeric")
    void itShouldReturnEmptyWhenATimestampClaimStringIsNotNumeric() {
        String tokenValue = createToken(
                """
                {"typ":"JWT","alg":"none"}
                """,
                """
                {"customTimestamp":"not-a-timestamp"}
                """
        );

        JWT token = JWT.decode(tokenValue);

        assertThat(token.getTimestampClaim("customTimestamp")).isEmpty();
    }

    @Test
    @DisplayName("It should return string list claims by name")
    void itShouldReturnStringListClaimsByName() {
        JWT token = JWT.decode(dummyToken);

        assertThat(token.getStringListClaim("Role"))
                .containsExactly("Manager", "Project Administrator");

        assertThat(token.getStringListClaim("Group"))
                .containsExactly("Manager", "Project Administrator");
    }

    @Test
    @DisplayName("It should return roles from the default roles claim")
    void itShouldReturnRolesFromTheDefaultRolesClaim() {
        String tokenValue = createToken(
                """
                {"typ":"JWT","alg":"none"}
                """,
                """
                {"roles":["Admin","User"]}
                """
        );

        JWT token = JWT.decode(tokenValue);

        assertThat(token.getRoles()).containsExactly("Admin", "User");
    }

    @Test
    @DisplayName("It should return roles from a custom roles claim")
    void itShouldReturnRolesFromACustomRolesClaim() {
        JWT token = JWT.decode(dummyToken);

        assertThat(token.getRoles("Role"))
                .containsExactly("Manager", "Project Administrator");
    }

    @Test
    @DisplayName("It should return groups from the default groups claim")
    void itShouldReturnGroupsFromTheDefaultGroupsClaim() {
        String tokenValue = createToken(
                """
                {"typ":"JWT","alg":"none"}
                """,
                """
                {"groups":["Developers","Administrators"]}
                """
        );

        JWT token = JWT.decode(tokenValue);

        assertThat(token.getGroups())
                .containsExactly("Developers", "Administrators");
    }

    @Test
    @DisplayName("It should return empty for missing claims")
    void itShouldReturnEmptyForMissingClaims() {
        JWT token = JWT.decode(dummyToken);

        assertThat(token.getClaimJson("missing")).isEmpty();
        assertThat(token.getStringClaim("missing")).isEmpty();
        assertThat(token.getLongClaim("missing")).isEmpty();
        assertThat(token.getIntegerClaim("missing")).isEmpty();
        assertThat(token.getBooleanClaim("missing")).isEmpty();
        assertThat(token.getTimestampClaim("missing")).isEmpty();
        assertThat(token.getStringListClaim("missing")).isEmpty();
    }

    @Test
    @DisplayName("It should return empty when claim type does not match requested type")
    void itShouldReturnEmptyWhenClaimTypeDoesNotMatchRequestedType() {
        String tokenValue = createToken(
                """
                {"typ":"JWT","alg":"none"}
                """,
                """
                {
                  "stringValue":"hello",
                  "numberValue":123,
                  "booleanValue":true,
                  "arrayValue":["one","two"]
                }
                """
        );

        JWT token = JWT.decode(tokenValue);

        assertThat(token.getStringClaim("numberValue")).isEmpty();
        assertThat(token.getLongClaim("stringValue")).isEmpty();
        assertThat(token.getIntegerClaim("stringValue")).isEmpty();
        assertThat(token.getBooleanClaim("stringValue")).isEmpty();
        assertThat(token.getStringListClaim("stringValue")).isEmpty();
    }

    @Test
    @DisplayName("It should be expired when the expiration is before the clock instant")
    void itShouldBeExpiredWhenTheExpirationIsBeforeTheClockInstant() {
        String tokenValue = createToken(
                """
                {"typ":"JWT","alg":"none"}
                """,
                """
                {"exp":1000}
                """
        );

        JWT token = JWT.decode(tokenValue);
        Clock clock = fixedClock(Instant.ofEpochSecond(1001));

        assertThat(token.isExpired(clock)).isTrue();
        assertThat(token.isNotExpired(clock)).isFalse();
    }

    @Test
    @DisplayName("It should not be expired when the expiration is after the clock instant")
    void itShouldNotBeExpiredWhenTheExpirationIsAfterTheClockInstant() {
        String tokenValue = createToken(
                """
                {"typ":"JWT","alg":"none"}
                """,
                """
                {"exp":1001}
                """
        );

        JWT token = JWT.decode(tokenValue);
        Clock clock = fixedClock(Instant.ofEpochSecond(1000));

        assertThat(token.isExpired(clock)).isFalse();
        assertThat(token.isNotExpired(clock)).isTrue();
    }

    @Test
    @DisplayName("It should be expired when the expiration equals the clock instant")
    void itShouldBeExpiredWhenTheExpirationEqualsTheClockInstant() {
        String tokenValue = createToken(
                """
                {"typ":"JWT","alg":"none"}
                """,
                """
                {"exp":1000}
                """
        );

        JWT token = JWT.decode(tokenValue);
        Clock clock = fixedClock(Instant.ofEpochSecond(1000));

        assertThat(token.isExpired(clock)).isTrue();
        assertThat(token.isNotExpired(clock)).isFalse();
    }

    @Test
    @DisplayName("It should not be expired when the expiration claim is missing")
    void itShouldNotBeExpiredWhenTheExpirationClaimIsMissing() {
        String tokenValue = createToken(
                """
                {"typ":"JWT","alg":"none"}
                """,
                """
                {"iss":"issuer"}
                """
        );

        JWT token = JWT.decode(tokenValue);
        Clock clock = fixedClock(Instant.ofEpochSecond(1000));

        assertThat(token.isExpired(clock)).isFalse();
        assertThat(token.isNotExpired(clock)).isTrue();
    }

    @Test
    @DisplayName("It should be active when not before is missing and the token is not expired")
    void itShouldBeActiveWhenNotBeforeIsMissingAndTheTokenIsNotExpired() {
        String tokenValue = createToken(
                """
                {"typ":"JWT","alg":"none"}
                """,
                """
                {"exp":2000}
                """
        );

        JWT token = JWT.decode(tokenValue);
        Clock clock = fixedClock(Instant.ofEpochSecond(1000));

        assertThat(token.isActive(clock)).isTrue();
    }

    @Test
    @DisplayName("It should be active when not before is before the clock instant and the token is not expired")
    void itShouldBeActiveWhenNotBeforeIsBeforeTheClockInstantAndTheTokenIsNotExpired() {
        String tokenValue = createToken(
                """
                {"typ":"JWT","alg":"none"}
                """,
                """
                {"nbf":999,"exp":2000}
                """
        );

        JWT token = JWT.decode(tokenValue);
        Clock clock = fixedClock(Instant.ofEpochSecond(1000));

        assertThat(token.isActive(clock)).isTrue();
    }

    @Test
    @DisplayName("It should not be active when not before is after the clock instant")
    void itShouldNotBeActiveWhenNotBeforeIsAfterTheClockInstant() {
        String tokenValue = createToken(
                """
                {"typ":"JWT","alg":"none"}
                """,
                """
                {"nbf":1001,"exp":2000}
                """
        );

        JWT token = JWT.decode(tokenValue);
        Clock clock = fixedClock(Instant.ofEpochSecond(1000));

        assertThat(token.isActive(clock)).isFalse();
    }

    @Test
    @DisplayName("It should not be active when the token is expired")
    void itShouldNotBeActiveWhenTheTokenIsExpired() {
        String tokenValue = createToken(
                """
                {"typ":"JWT","alg":"none"}
                """,
                """
                {"nbf":500,"exp":1000}
                """
        );

        JWT token = JWT.decode(tokenValue);
        Clock clock = fixedClock(Instant.ofEpochSecond(1000));

        assertThat(token.isActive(clock)).isFalse();
    }

    @Test
    @DisplayName("It should throw when token is null")
    void itShouldThrowWhenTokenIsNull() {
        assertThatThrownBy(() -> JWT.decode(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("token must not be null");
    }

    @Test
    @DisplayName("It should throw when token does not have exactly three parts")
    void itShouldThrowWhenTokenDoesNotHaveExactlyThreeParts() {
        assertThatThrownBy(() -> JWT.decode("header.payload"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("JWT must contain exactly 3 parts");
    }

    @Test
    @DisplayName("It should throw when the header is not valid JSON")
    void itShouldThrowWhenTheHeaderIsNotValidJson() {
        String tokenValue = encode("not-json") + "." + encode("{}") + ".";

        assertThatThrownBy(() -> JWT.decode(tokenValue))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("JWT part is not a valid JSON object");
    }

    @Test
    @DisplayName("It should throw when the payload is not valid JSON")
    void itShouldThrowWhenThePayloadIsNotValidJson() {
        String tokenValue = encode("{}") + "." + encode("not-json") + ".";

        assertThatThrownBy(() -> JWT.decode(tokenValue))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("JWT part is not a valid JSON object");
    }

    @Test
    @DisplayName("It should throw when the header is not a JSON object")
    void itShouldThrowWhenTheHeaderIsNotAJsonObject() {
        String tokenValue = encode("[]") + "." + encode("{}") + ".";

        assertThatThrownBy(() -> JWT.decode(tokenValue))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("JWT part must be a JSON object");
    }

    @Test
    @DisplayName("It should throw when the payload is not a JSON object")
    void itShouldThrowWhenThePayloadIsNotAJsonObject() {
        String tokenValue = encode("{}") + "." + encode("[]") + ".";

        assertThatThrownBy(() -> JWT.decode(tokenValue))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("JWT part must be a JSON object");
    }

    @Test
    @DisplayName("It should throw when claim name is null")
    void itShouldThrowWhenClaimNameIsNull() {
        JWT token = JWT.decode(dummyToken);

        assertThatThrownBy(() -> token.getClaimJson(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("name must not be null");
    }

    @Test
    @DisplayName("It should throw when clock is null while checking expiration")
    void itShouldThrowWhenClockIsNullWhileCheckingExpiration() {
        JWT token = JWT.decode(dummyToken);

        assertThatThrownBy(() -> token.isExpired(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("clock must not be null");
    }

    @Test
    @DisplayName("It should throw when clock is null while checking active status")
    void itShouldThrowWhenClockIsNullWhileCheckingActiveStatus() {
        JWT token = JWT.decode(dummyToken);

        assertThatThrownBy(() -> token.isActive(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("clock must not be null");
    }

    @Test
    @DisplayName("It should include useful metadata in toString")
    void itShouldIncludeUsefulMetadataInToString() {
        JWT token = JWT.decode(dummyToken);

        assertThat(token.toString())
                .contains("algorithm=HS256")
                .contains("type=JWT")
                .contains("issuer=Online JWT Builder")
                .contains("subject=jrocket@example.com")
                .contains("issuedAt=" + issuedAt)
                .contains("expiresAt=" + expiresAt)
                .contains("claimNames=");
    }

    private static String createToken(String headerJson, String payloadJson) {
        return encode(headerJson) + "." + encode(payloadJson) + ".";
    }

    private static String encode(String value) {
        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static Clock fixedClock(Instant instant) {
        return Clock.fixed(instant, ZoneOffset.UTC);
    }
}