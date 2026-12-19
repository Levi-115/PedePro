package com.pedepro.common.security;

import com.pedepro.common.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);
    private static final int MIN_SECRET_BYTES = 32;
    private static final String CLAIM_RESTAURANT_ID = "restaurantId";
    private static final String CLAIM_EMAIL = "email";
    private static final String CLAIM_ROLE = "role";

    private final SecretKey signingKey;
    private final long expirationHours;
    private final Clock clock;

    public JwtService(JwtProperties jwtProperties, Clock clock) {
        String secret = jwtProperties.secret();
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("pedepro.jwt.secret must not be blank");
        }
        byte[] secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("pedepro.jwt.secret must be at least 32 bytes for HS256");
        }
        if (jwtProperties.expirationHours() <= 0) {
            throw new IllegalStateException("pedepro.jwt.expiration-hours must be greater than zero");
        }
        this.signingKey = Keys.hmacShaKeyFor(secretBytes);
        this.expirationHours = jwtProperties.expirationHours();
        this.clock = clock;
    }

    public IssuedToken generateToken(UUID userId, UUID restaurantId, String email, String role) {
        Instant now = clock.instant();
        Instant expiresAt = now.plus(expirationHours, ChronoUnit.HOURS);

        String token = Jwts.builder()
                .subject(userId.toString())
                .claim(CLAIM_RESTAURANT_ID, restaurantId.toString())
                .claim(CLAIM_EMAIL, email)
                .claim(CLAIM_ROLE, role)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();

        return new IssuedToken(token, expiresAt);
    }

    public Optional<AuthenticatedOwner> parseToken(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .clock(() -> Date.from(clock.instant()))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            String subject = claims.getSubject();
            String restaurantId = claims.get(CLAIM_RESTAURANT_ID, String.class);
            String email = claims.get(CLAIM_EMAIL, String.class);
            String role = claims.get(CLAIM_ROLE, String.class);

            if (isBlank(subject) || isBlank(restaurantId) || isBlank(email) || isBlank(role)) {
                return Optional.empty();
            }

            return Optional.of(
                    new AuthenticatedOwner(UUID.fromString(subject), UUID.fromString(restaurantId), email, role));
        } catch (JwtException | IllegalArgumentException ex) {
            log.debug("Rejected invalid JWT: {}", ex.getMessage());
            return Optional.empty();
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
