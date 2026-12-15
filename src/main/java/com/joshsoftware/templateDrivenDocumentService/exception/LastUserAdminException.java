package com.joshsoftware.templateDrivenDocumentService.exception;

import com.joshsoftware.templateDrivenDocumentService.enums.ErrorCode;

// Disabling, or removing USER_ADMIN from, the last active user admin. Returns 409.
public class LastUserAdminException extends AppException {

    public LastUserAdminException(String username) {
        super(ErrorCode.LAST_USER_ADMIN, "Last active USER_ADMIN username=" + username);
    }
}
