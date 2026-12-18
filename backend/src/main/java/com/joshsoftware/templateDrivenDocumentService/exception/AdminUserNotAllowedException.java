package com.joshsoftware.templateDrivenDocumentService.exception;

import com.joshsoftware.templateDrivenDocumentService.enums.ErrorCode;

// The header names an unknown or DISABLED admin user. Returns 403.
public class AdminUserNotAllowedException extends AppException {

    public AdminUserNotAllowedException(String username) {
        super(ErrorCode.ADMIN_USER_NOT_ALLOWED, "Admin user not allowed username=" + username);
    }
}
