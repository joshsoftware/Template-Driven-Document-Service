package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception;

import com.joshsoftware.templateDrivenDocumentService.engine.common.exception.EngineException;
import lombok.Getter;

// A builder upload breaks a rule; the message is safe to show the designer (keys only, no values)
@Getter
public class UploadException extends EngineException {

    private final UploadViolationRule rule;
    // Full path of the broken key, or null when the rule is about the whole file
    private final String field;

    public UploadException(UploadViolationRule rule, String field, String message) {
        super(message);
        this.rule = rule;
        this.field = field;
    }

    public UploadException(UploadViolationRule rule, String field, String message, Throwable cause) {
        super(message, cause);
        this.rule = rule;
        this.field = field;
    }
}
