package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.rule;

import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.GenerationViolationRule;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.MappingGenerationException;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.FieldPair;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.util.PathLists;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;

// Rule A (a plain bank path) and rule B (a keyword) for a template value
public final class SingleValueRule {

    private SingleValueRule() {
    }

    public static JsonNode apply(FieldPair pair) {
        if (pair.isKeyword()) {
            return pair.keyword().mappingValue();
        }
        if (pair.bank().contains(PathLists.LIST)) {
            throw MappingGenerationException.of(GenerationViolationRule.LIST_COUNT_MISMATCH, pair.field(), pair.field());
        }
        return JsonNodeFactory.instance.stringNode(pair.bank());
    }
}
