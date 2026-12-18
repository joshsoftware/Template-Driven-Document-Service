package com.joshsoftware.templateDrivenDocumentService.exception;

import com.joshsoftware.templateDrivenDocumentService.enums.ErrorCode;

// The bearer token is malformed, forged, expired, from another issuer, or revoked. Returns 401.
public class InvalidTokenException extends AppException {

    public InvalidTokenException(String reason) {
        super(ErrorCode.INVALID_TOKEN, "Invalid admin access token: " + reason);
    }
}
