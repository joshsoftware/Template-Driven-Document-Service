package com.joshsoftware.templateDrivenDocumentService.exception;

import com.joshsoftware.templateDrivenDocumentService.enums.ErrorCode;

// Login failed. The detail (logged only) says why; the client always gets the same 401.
public class InvalidCredentialsException extends AppException {

    public InvalidCredentialsException(String detail) {
        super(ErrorCode.INVALID_CREDENTIALS, detail);
    }
}
