package com.joshsoftware.templateDrivenDocumentService.dto.response.admin;

import java.time.Instant;

// POST /admin/auth/login and /admin/auth/change-password. Send accessToken as "Authorization: Bearer <token>"
// on every other admin request. The token is a credential: never logged, and toString leaves it out.
public record LoginResponseDTO(String accessToken, String tokenType, Instant expiresAt, CurrentUserResponseDTO user) {

    @Override
    public String toString() {
        return "LoginResponseDTO[accessToken=<redacted>, tokenType=" + tokenType + ", expiresAt=" + expiresAt
                + ", user=" + user + "]";
    }
}
