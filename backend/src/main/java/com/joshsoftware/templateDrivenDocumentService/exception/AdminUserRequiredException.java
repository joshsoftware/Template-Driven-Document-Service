package com.joshsoftware.templateDrivenDocumentService.exception;

import com.joshsoftware.templateDrivenDocumentService.enums.ErrorCode;

// No access token on an admin request. Returns 401.
public class AdminUserRequiredException extends AppException {

    public AdminUserRequiredException(String detail) {
        super(ErrorCode.ADMIN_USER_REQUIRED, "Missing admin access token: " + detail);
    }
}
