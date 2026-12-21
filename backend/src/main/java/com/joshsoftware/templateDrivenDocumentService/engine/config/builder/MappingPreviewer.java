package com.joshsoftware.templateDrivenDocumentService.engine.config.builder;

import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.DocumentDefinitionParser;
import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.MappingDefinition;
import com.joshsoftware.templateDrivenDocumentService.engine.common.exception.InvalidDefinitionException;
import com.joshsoftware.templateDrivenDocumentService.engine.common.mapping.PayloadTransformer;
import com.joshsoftware.templateDrivenDocumentService.engine.config.check.CheckIssue;
import com.joshsoftware.templateDrivenDocumentService.engine.config.check.TemplateChecker;
import tools.jackson.databind.JsonNode;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

// Step 3: runs a mapping over the sample payload with no contract. Same transform as the generate path,
// so dates stay the payload's strings (contract typing happens later, in the validator).
public final class MappingPreviewer {

    private final DocumentDefinitionParser parser;
    private final TemplateChecker checker;
    private final Clock clock;

    public MappingPreviewer(DocumentDefinitionParser parser, TemplateChecker checker, Clock clock) {
        this.parser = Objects.requireNonNull(parser, "parser");
        this.checker = Objects.requireNonNull(checker, "checker");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    // templateData is optional: with it, the issues also say which keys are unmapped or differently shaped
    public MappingPreview preview(String mappingJson, JsonNode payload, JsonNode templateData) {
        Objects.requireNonNull(payload, "payload");
        List<CheckIssue> issues = checker.checkMapping(mappingJson, payload, templateData);
        MappingDefinition mapping;
        try {
            mapping = parser.parseMapping(mappingJson);
        } catch (InvalidDefinitionException e) {
            // Already reported as INVALID_MAPPING by the checker
            return new MappingPreview(null, issues);
        }
        JsonNode mapped = new PayloadTransformer(LocalDateTime.now(clock), mapping.dateFormats())
                .mapObject(mapping.rules(), payload);
        return new MappingPreview(mapped, issues);
    }

    public MappingPreview preview(String mappingJson, JsonNode payload) {
        return preview(mappingJson, payload, null);
    }
}
