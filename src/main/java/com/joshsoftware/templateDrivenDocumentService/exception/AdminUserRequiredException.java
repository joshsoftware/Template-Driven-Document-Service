package com.joshsoftware.templateDrivenDocumentService.exception;

import com.joshsoftware.templateDrivenDocumentService.enums.ErrorCode;

// No trusted user header on an admin request. Returns 401.
public class AdminUserRequiredException extends AppException {

    public AdminUserRequiredException(String header) {
        super(ErrorCode.ADMIN_USER_REQUIRED, "Missing admin user header " + header);
    }
}
