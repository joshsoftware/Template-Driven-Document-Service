package com.joshsoftware.templateDrivenDocumentService.exception;

import com.joshsoftware.templateDrivenDocumentService.enums.ErrorCode;

// The user must change the password a user admin set before calling anything else. Returns 403.
public class PasswordChangeRequiredException extends AppException {

    public PasswordChangeRequiredException(String username) {
        super(ErrorCode.PASSWORD_CHANGE_REQUIRED, "Password change required username=" + username);
    }
}
