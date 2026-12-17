package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception;

import com.joshsoftware.templateDrivenDocumentService.engine.common.exception.EngineException;
import lombok.Getter;

// Pairs that mapping.json cannot express; the message is safe to show the designer (paths only)
@Getter
public class MappingGenerationException extends EngineException {

    private final MappingGenerationViolationRule rule;
    // Template path (or filter key) at fault, or null when the rule is about the whole mapping
    private final String field;

    public MappingGenerationException(MappingGenerationViolationRule rule, String field, String message) {
        super(message);
        this.rule = rule;
        this.field = field;
    }

    // Message built from the rule's template
    public static MappingGenerationException of(MappingGenerationViolationRule rule, String field, Object... args) {
        return new MappingGenerationException(rule, field, rule.message(args));
    }
}
