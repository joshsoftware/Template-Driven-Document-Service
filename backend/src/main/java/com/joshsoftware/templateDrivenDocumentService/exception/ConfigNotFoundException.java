package com.joshsoftware.templateDrivenDocumentService.exception;

import com.joshsoftware.templateDrivenDocumentService.enums.ErrorCode;

// No ACTIVE version for the templateId and version of a generate request. Returns 404.
public class ConfigNotFoundException extends AppException {

    public ConfigNotFoundException(String templateId, int version) {
        super(ErrorCode.CONFIG_NOT_FOUND,
                "No ACTIVE template for templateId=%s version=%d".formatted(templateId, version));
    }
}
