package com.joshsoftware.templateDrivenDocumentService.exception;

import com.joshsoftware.templateDrivenDocumentService.enums.ErrorCode;

// Unknown draftId. Returns 404.
public class DraftNotFoundException extends AppException {

    public DraftNotFoundException(String draftId) {
        super(ErrorCode.DRAFT_NOT_FOUND, "No draft draftId=" + draftId);
    }
}
