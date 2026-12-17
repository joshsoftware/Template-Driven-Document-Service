package com.joshsoftware.templateDrivenDocumentService.exception;

import com.joshsoftware.templateDrivenDocumentService.enums.ErrorCode;

// Unknown username on a /users path. Returns 404.
public class UserNotFoundException extends AppException {

    public UserNotFoundException(String username) {
        super(ErrorCode.USER_NOT_FOUND, "No admin user username=" + username);
    }
}
