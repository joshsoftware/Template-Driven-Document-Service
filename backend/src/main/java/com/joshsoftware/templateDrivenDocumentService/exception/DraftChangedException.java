package com.joshsoftware.templateDrivenDocumentService.exception;

import com.joshsoftware.templateDrivenDocumentService.enums.ErrorCode;

import java.util.UUID;

// The draft's lockVersion doesn't match: someone else saved it first. Returns 409.
public class DraftChangedException extends AppException {

    public DraftChangedException(UUID draftId) {
        super(ErrorCode.DRAFT_CHANGED, "Stale lockVersion draftId=" + draftId);
    }
}
