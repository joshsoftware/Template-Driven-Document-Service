package com.joshsoftware.templateDrivenDocumentService.exception;

import com.joshsoftware.templateDrivenDocumentService.enums.ErrorCode;

// Another admin user already has this email. Returns 409. The detail carries the masked email only.
public class EmailExistsException extends AppException {

    public EmailExistsException(String maskedEmail) {
        super(ErrorCode.EMAIL_EXISTS, "Admin user email exists email=" + maskedEmail);
    }
}
