package com.joshsoftware.templateDrivenDocumentService.exception;

import com.joshsoftware.templateDrivenDocumentService.enums.ErrorCode;

// Action not allowed in the current stage or status. Returns 409.
public class InvalidStateTransitionException extends AppException {

    public InvalidStateTransitionException(String detail) {
        super(ErrorCode.INVALID_STATE_TRANSITION, detail);
    }
}
