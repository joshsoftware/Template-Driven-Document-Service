package com.joshsoftware.templateDrivenDocumentService.exception;

import com.joshsoftware.templateDrivenDocumentService.enums.ErrorCode;

// Preview or dry-run could not run: a part fails verification, or mapping / rendering failed. Returns 422.
public class PreviewFailedException extends AppException {

    public PreviewFailedException(String detail) {
        super(ErrorCode.PREVIEW_FAILED, detail);
    }

    public PreviewFailedException(String detail, Throwable cause) {
        super(ErrorCode.PREVIEW_FAILED, detail, cause);
    }
}
