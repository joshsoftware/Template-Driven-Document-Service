package com.joshsoftware.templateDrivenDocumentService.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

// Template admin settings (tdds.admin.*), Template Admin LLD v2 §1.4, §1.5.
// Holds secrets (JWT secret, bootstrap password): toString never prints them.
@Validated
@ConfigurationProperties(prefix = "tdds.admin")
public record AdminProperties(
        // When set and there is no ACTIVE USER_ADMIN, this user is created (or enabled) with role USER_ADMIN
        // at startup. Leave the three bootstrap settings unset after the first deployment.
        String bootstrapUserAdmin,
        // Login email and one-time password of the bootstrap user admin, who must change it at first login.
        // Needed when the user has no email or password yet; when given, they replace the stored ones.
        String bootstrapEmail,
        String bootstrapPassword,
        @Valid @NotNull @DefaultValue Jwt jwt,
        @Valid @NotNull @DefaultValue Login login,
        // Upload limits for a draft's parts, in bytes (UTF-8)
        @Min(1) @DefaultValue("524288") int maxHtmlBytes,
        @Min(1) @DefaultValue("262144") int maxJsonBytes) {

    public boolean hasBootstrapUserAdmin() {
        return hasText(bootstrapUserAdmin);
    }

    @Override
    public String toString() {
        return "AdminProperties[bootstrapUserAdmin=" + bootstrapUserAdmin + ", bootstrapEmail=<redacted>"
                + ", bootstrapPassword=<redacted>, jwt=" + jwt + ", login=" + login
                + ", maxHtmlBytes=" + maxHtmlBytes + ", maxJsonBytes=" + maxJsonBytes + "]";
    }

    // Access tokens (HS256). The secret is at least 32 bytes and comes from TDDS_ADMIN_JWT_SECRET.
    // Without one, a random key is made at startup only when allowGeneratedSecret is true (development):
    // tokens then stop working on restart and are not accepted by other instances.
    public record Jwt(
            String secret,
            @DefaultValue("false") boolean allowGeneratedSecret,
            @NotNull @DefaultValue("1h") Duration ttl,
            @NotBlank @DefaultValue("tdds-admin") String issuer) {

        public boolean hasSecret() {
            return hasText(secret);
        }

        @Override
        public String toString() {
            return "Jwt[secret=<redacted>, allowGeneratedSecret=" + allowGeneratedSecret + ", ttl=" + ttl
                    + ", issuer=" + issuer + "]";
        }
    }

    // Brute-force guard: after maxFailedAttempts wrong passwords in a row the user cannot log in for lockDuration.
    public record Login(
            @Min(1) @DefaultValue("5") int maxFailedAttempts,
            @NotNull @DefaultValue("15m") Duration lockDuration) {
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
