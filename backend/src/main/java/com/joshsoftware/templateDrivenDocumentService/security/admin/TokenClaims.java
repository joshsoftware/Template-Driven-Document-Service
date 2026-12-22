package com.joshsoftware.templateDrivenDocumentService.security.admin;

// What a verified access token says: whose it is, and the user's token_version when it was issued.
public record TokenClaims(String username, int tokenVersion) {
}
