package com.joshsoftware.templateDrivenDocumentService.exception;

import com.joshsoftware.templateDrivenDocumentService.enums.ErrorCode;

// Uploaded content over a size limit, a JSON part that isn't an object, or content and copyFrom both sent. Returns 400.
public class InvalidUploadException extends AppException {

    public InvalidUploadException(String detail) {
        super(ErrorCode.INVALID_UPLOAD, detail);
    }
}
