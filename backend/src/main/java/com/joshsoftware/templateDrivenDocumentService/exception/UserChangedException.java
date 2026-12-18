package com.joshsoftware.templateDrivenDocumentService.exception;

import com.joshsoftware.templateDrivenDocumentService.enums.ErrorCode;

// The admin user's lockVersion doesn't match. Returns 409.
public class UserChangedException extends AppException {

    public UserChangedException(String username) {
        super(ErrorCode.USER_CHANGED, "Stale lockVersion username=" + username);
    }
}
