package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.rule;

import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.MappingGenerationViolationRule;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.MappingGenerationException;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.FieldMappingPair;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.util.PathUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;

// Rule A (a plain bank path) and rule B (a keyword) for a template value
public final class DirectValueRule {

    private DirectValueRule() {
    }

    public static JsonNode apply(FieldMappingPair pair) {
        if (pair.isKeyword()) {
            return pair.keyword().mappingValue();
        }
        if (pair.bank().contains(PathUtils.LIST)) {
            throw MappingGenerationException.of(MappingGenerationViolationRule.LIST_COUNT_MISMATCH,
                    pair.field(), pair.field());
        }
        return JsonNodeFactory.instance.stringNode(pair.bank());
    }
}
