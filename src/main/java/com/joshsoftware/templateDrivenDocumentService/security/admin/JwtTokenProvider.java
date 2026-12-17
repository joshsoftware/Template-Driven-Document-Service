package com.joshsoftware.templateDrivenDocumentService.security.admin;

import com.joshsoftware.templateDrivenDocumentService.config.AdminProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

// Issues and verifies admin access tokens: HS256 JWTs carrying the username (sub) and token_version (ver).
// Tokens are never logged. A token is only as good as its user's row: AdminUserResolver still checks
// that the user is ACTIVE and that ver matches, so a password change, reset or disable revokes it at once.
@Slf4j
@Component
public class JwtTokenProvider {

    static final String VERSION_CLAIM = "ver";
    // HS256 needs a key of at least 256 bits
    private static final int MIN_SECRET_BYTES = 32;

    private final SecretKey key;
    private final Duration ttl;
    private final String issuer;
    private final Clock clock;

    public JwtTokenProvider(AdminProperties properties, Clock clock) {
        AdminProperties.Jwt jwt = properties.jwt();
        this.key = signingKey(jwt);
        this.ttl = jwt.ttl();
        this.issuer = jwt.issuer();
        this.clock = clock;
    }

    public IssuedToken issue(String username, int tokenVersion) {
        Instant now = clock.instant();
        Instant expiresAt = now.plus(ttl);
        String token = Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer(issuer)
                .subject(username)
                .claim(VERSION_CLAIM, tokenVersion)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
        return new IssuedToken(token, expiresAt);
    }

    // Empty when the token is malformed, not signed with our key, expired, or from another issuer
    public Optional<TokenClaims> verify(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .requireIssuer(issuer)
                    .clock(() -> Date.from(clock.instant()))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            Integer version = claims.get(VERSION_CLAIM, Integer.class);
            if (claims.getSubject() == null || version == null) {
                return Optional.empty();
            }
            return Optional.of(new TokenClaims(claims.getSubject(), version));
        } catch (JwtException | IllegalArgumentException e) {
            // The exception type is enough; its message can quote token content
            log.debug("[JwtTokenProvider#verify] rejected reason={}", e.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    private static SecretKey signingKey(AdminProperties.Jwt jwt) {
        if (jwt.hasSecret()) {
            byte[] secret = jwt.secret().getBytes(StandardCharsets.UTF_8);
            if (secret.length < MIN_SECRET_BYTES) {
                throw new IllegalStateException(
                        "tdds.admin.jwt.secret must be at least " + MIN_SECRET_BYTES + " bytes");
            }
            return Keys.hmacShaKeyFor(secret);
        }
        if (!jwt.allowGeneratedSecret()) {
            throw new IllegalStateException("tdds.admin.jwt.secret (TDDS_ADMIN_JWT_SECRET) is required");
        }
        log.warn("[JwtTokenProvider] no tdds.admin.jwt.secret: using a random key; admin tokens stop working on "
                + "restart and are not accepted by other instances. Development only.");
        return Jwts.SIG.HS256.key().build();
    }
}
