package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping;

import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.GenerationViolationRule;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.MappingGenerationException;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;

// Pairs -> mapping.json (design §6). Decisions read only '.', '[]', the filters and the keyword enum, never names.
public final class MappingGenerator {

    private MappingGenerator() {
    }

    // Stops at the first pair mapping.json cannot express
    public static ObjectNode generate(RawMapping raw) {
        if (raw.fields().isEmpty()) {
            throw MappingGenerationException.of(GenerationViolationRule.NO_FIELDS, null);
        }
        List<FieldPair> pairs = raw.fields().entrySet().stream()
                .map(field -> FieldPair.of(field.getKey(), field.getValue()))
                .toList();

        TransformBuilder builder = new TransformBuilder(raw.filters());
        ObjectNode transform = builder.build(pairs, "");
        for (String filterPath : raw.filters().keySet()) {
            if (!builder.isUsed(filterPath)) {
                throw MappingGenerationException.of(GenerationViolationRule.UNUSED_FILTER, filterPath, filterPath);
            }
        }

        ObjectNode mapping = JsonNodeFactory.instance.objectNode();
        if (!raw.dateFormats().isEmpty()) {
            ObjectNode dateFormats = mapping.putObject("dateFormats");
            raw.dateFormats().forEach(dateFormats::put);
        }
        mapping.set("transform", transform);
        return mapping;
    }
}
