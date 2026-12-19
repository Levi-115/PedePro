package com.pedepro.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.pedepro.common.config.JwtProperties;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String TEST_SECRET = "unit-test-secret-key-at-least-32-bytes-long";
    private static final String OTHER_SECRET = "different-secret-key-at-least-32-bytes-long";
    private static final Instant FIXED_NOW = Instant.parse("2026-12-19T10:00:00Z");

    @Test
    void generatesAndParsesValidTokenWithExactClaims() {
        Clock clock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        JwtService jwtService = new JwtService(new JwtProperties(TEST_SECRET, 2), clock);

        UUID userId = UUID.randomUUID();
        UUID restaurantId = UUID.randomUUID();

        IssuedToken issued = jwtService.generateToken(userId, restaurantId, "ze@burgerdoze.com.br", "OWNER");

        assertThat(issued.token()).isNotBlank();
        assertThat(issued.expiresAt()).isEqualTo(FIXED_NOW.plus(2, ChronoUnit.HOURS));

        Optional<AuthenticatedOwner> parsed = jwtService.parseToken(issued.token());
        assertThat(parsed).isPresent();
        assertThat(parsed.get().userId()).isEqualTo(userId);
        assertThat(parsed.get().restaurantId()).isEqualTo(restaurantId);
        assertThat(parsed.get().email()).isEqualTo("ze@burgerdoze.com.br");
        assertThat(parsed.get().role()).isEqualTo("OWNER");
    }

    @Test
    void rejectsExpiredTokenUsingClock() {
        Clock issueClock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        JwtService issuer = new JwtService(new JwtProperties(TEST_SECRET, 1), issueClock);
        IssuedToken issued =
                issuer.generateToken(UUID.randomUUID(), UUID.randomUUID(), "ze@burgerdoze.com.br", "OWNER");

        Clock expiredClock = Clock.fixed(FIXED_NOW.plus(61, ChronoUnit.MINUTES), ZoneOffset.UTC);
        JwtService verifier = new JwtService(new JwtProperties(TEST_SECRET, 1), expiredClock);

        assertThat(verifier.parseToken(issued.token())).isEmpty();
    }

    @Test
    void rejectsTamperedAndWrongSecretTokens() {
        Clock clock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        JwtService issuer = new JwtService(new JwtProperties(TEST_SECRET, 1), clock);
        JwtService wrongKeyVerifier = new JwtService(new JwtProperties(OTHER_SECRET, 1), clock);

        IssuedToken issued =
                issuer.generateToken(UUID.randomUUID(), UUID.randomUUID(), "ze@burgerdoze.com.br", "OWNER");
        String tampered = issued.token().substring(0, issued.token().length() - 2) + "xx";

        assertThat(issuer.parseToken(tampered)).isEmpty();
        assertThat(wrongKeyVerifier.parseToken(issued.token())).isEmpty();
    }

    @Test
    void rejectsNullBlankAndMalformedTokens() {
        Clock clock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        JwtService jwtService = new JwtService(new JwtProperties(TEST_SECRET, 1), clock);

        assertThat(jwtService.parseToken(null)).isEmpty();
        assertThat(jwtService.parseToken("   ")).isEmpty();
        assertThat(jwtService.parseToken("not.a.jwt")).isEmpty();
    }

    @Test
    void rejectsSecretShorterThan32BytesOnStartup() {
        Clock clock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);

        assertThatThrownBy(() -> new JwtService(new JwtProperties("too-short-secret", 1), clock))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32 bytes");
    }
}
