package com.joshsoftware.templateDrivenDocumentService.security.admin;

import java.time.Instant;

// A signed access token and when it expires. The token is a credential: never log it.
public record IssuedToken(String value, Instant expiresAt) {

    @Override
    public String toString() {
        return "IssuedToken[value=<redacted>, expiresAt=" + expiresAt + "]";
    }
}
