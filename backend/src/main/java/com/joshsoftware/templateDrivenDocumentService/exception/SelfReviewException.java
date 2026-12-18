package com.joshsoftware.templateDrivenDocumentService.exception;

import com.joshsoftware.templateDrivenDocumentService.enums.ErrorCode;

import java.util.UUID;

// Approve or reject by the draft's creator, submitter or last editor (maker-checker). Returns 403.
public class SelfReviewException extends AppException {

    public SelfReviewException(String username, UUID draftId) {
        super(ErrorCode.SELF_REVIEW, "username=%s cannot review draftId=%s".formatted(username, draftId));
    }
}
