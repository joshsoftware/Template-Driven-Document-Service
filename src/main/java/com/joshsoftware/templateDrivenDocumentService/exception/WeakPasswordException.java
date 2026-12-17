package com.joshsoftware.templateDrivenDocumentService.exception;

import com.joshsoftware.templateDrivenDocumentService.enums.ErrorCode;

// A new password breaks the password rules (length, or the same as the current one). Returns 400.
public class WeakPasswordException extends AppException {

    public WeakPasswordException(String rule) {
        super(ErrorCode.WEAK_PASSWORD, "Weak password: " + rule);
    }
}
