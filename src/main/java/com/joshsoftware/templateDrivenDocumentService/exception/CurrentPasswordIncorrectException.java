package com.joshsoftware.templateDrivenDocumentService.exception;

import com.joshsoftware.templateDrivenDocumentService.enums.ErrorCode;

// Change password with a wrong current password. Returns 400.
public class CurrentPasswordIncorrectException extends AppException {

    public CurrentPasswordIncorrectException(String username) {
        super(ErrorCode.CURRENT_PASSWORD_INCORRECT, "Current password incorrect username=" + username);
    }
}
