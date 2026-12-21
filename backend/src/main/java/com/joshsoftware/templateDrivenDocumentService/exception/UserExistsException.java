package com.joshsoftware.templateDrivenDocumentService.exception;

import com.joshsoftware.templateDrivenDocumentService.enums.ErrorCode;

// Create with a username that already exists. Returns 409.
public class UserExistsException extends AppException {

    public UserExistsException(String username) {
        super(ErrorCode.USER_EXISTS, "Admin user exists username=" + username);
    }
}
