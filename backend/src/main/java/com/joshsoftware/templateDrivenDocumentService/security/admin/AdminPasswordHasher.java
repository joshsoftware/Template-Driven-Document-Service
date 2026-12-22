package com.joshsoftware.templateDrivenDocumentService.security.admin;

import com.joshsoftware.templateDrivenDocumentService.constants.AdminConstants;
import com.joshsoftware.templateDrivenDocumentService.exception.WeakPasswordException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

// Admin password rules and BCrypt hashing. Plain passwords never leave this class, and are never logged.
@Component
public class AdminPasswordHasher {

    private final PasswordEncoder passwordEncoder;
    // Hash of a random value nobody knows, made at startup: checked against when there is no real hash,
    // so a login for an unknown email takes as long as one with a wrong password
    private final String noUserHash;

    public AdminPasswordHasher(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
        this.noUserHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    // WEAK_PASSWORD when the password breaks the rules (the request DTO checks the length in characters too)
    public String hash(String rawPassword) {
        requireValid(rawPassword);
        return passwordEncoder.encode(rawPassword);
    }

    // False for a null hash (no password set), after spending the same time as a real check
    public boolean matches(String rawPassword, String hash) {
        if (rawPassword == null || tooLong(rawPassword)) {
            passwordEncoder.matches("", noUserHash);
            return false;
        }
        if (hash == null) {
            passwordEncoder.matches(rawPassword, noUserHash);
            return false;
        }
        return passwordEncoder.matches(rawPassword, hash);
    }

    // Spends the time of one check, for a login that fails before any hash is compared
    public void spendCheckTime() {
        passwordEncoder.matches("", noUserHash);
    }

    private static void requireValid(String rawPassword) {
        if (rawPassword == null || rawPassword.strip().length() < AdminConstants.PASSWORD_MIN_LENGTH) {
            throw new WeakPasswordException("shorter than " + AdminConstants.PASSWORD_MIN_LENGTH + " characters");
        }
        if (tooLong(rawPassword)) {
            throw new WeakPasswordException("longer than " + AdminConstants.PASSWORD_MAX_BYTES + " UTF-8 bytes");
        }
    }

    private static boolean tooLong(String rawPassword) {
        return rawPassword.getBytes(StandardCharsets.UTF_8).length > AdminConstants.PASSWORD_MAX_BYTES;
    }
}
