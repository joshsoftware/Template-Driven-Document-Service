package com.joshsoftware.templateDrivenDocumentService.exception;

import com.joshsoftware.templateDrivenDocumentService.enums.ErrorCode;

// A USER_ADMIN changing their own roles or disabling themselves. Returns 403.
public class SelfRoleChangeException extends AppException {

    public SelfRoleChangeException(String username) {
        super(ErrorCode.SELF_ROLE_CHANGE, "username=%s cannot change own roles or status".formatted(username));
    }
}
