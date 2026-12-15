package com.joshsoftware.templateDrivenDocumentService.exception;

import com.joshsoftware.templateDrivenDocumentService.enums.ErrorCode;

// The admin user lacks the role the endpoint needs. Returns 403.
public class RoleRequiredException extends AppException {

    public RoleRequiredException(String username, String roles) {
        super(ErrorCode.ROLE_REQUIRED, "username=%s needs one of %s".formatted(username, roles));
    }
}
