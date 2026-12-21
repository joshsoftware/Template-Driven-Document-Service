package com.joshsoftware.templateDrivenDocumentService.exception;

import com.joshsoftware.templateDrivenDocumentService.enums.ErrorCode;

// Unknown templateId / version on an admin path. Returns 404.
public class TemplateNotFoundException extends AppException {

    public TemplateNotFoundException(String templateId, Integer version) {
        super(ErrorCode.TEMPLATE_NOT_FOUND, "No template version templateId=%s version=%s".formatted(templateId, version));
    }
}
