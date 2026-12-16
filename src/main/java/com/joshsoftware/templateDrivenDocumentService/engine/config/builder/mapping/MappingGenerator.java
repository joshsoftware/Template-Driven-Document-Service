package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping;

import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.MappingGenerationViolationRule;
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
            throw MappingGenerationException.of(MappingGenerationViolationRule.NO_FIELDS, null);
        }
        List<FieldMappingPair> pairs = raw.fields().entrySet().stream()
                .map(field -> FieldMappingPair.of(field.getKey(), field.getValue()))
                .toList();

        TransformLevelBuilder builder = new TransformLevelBuilder(raw.filters());
        ObjectNode transform = builder.build(pairs, "");
        for (String filterPath : raw.filters().keySet()) {
            if (!builder.isUsed(filterPath)) {
                throw MappingGenerationException.of(MappingGenerationViolationRule.UNUSED_FILTER,
                        filterPath, filterPath);
            }
        }
        checkDateFormats(raw);

        ObjectNode mapping = JsonNodeFactory.instance.objectNode();
        if (!raw.dateFormats().isEmpty()) {
            ObjectNode dateFormats = mapping.putObject("dateFormats");
            raw.dateFormats().forEach(dateFormats::put);
        }
        mapping.set("transform", transform);
        return mapping;
    }

    // The engine refuses system.today() without dateFormats.date and system.now() without dateFormats.datetime
    private static void checkDateFormats(RawMapping raw) {
        raw.fields().forEach((templatePath, value) -> MappingKeyword.find(value)
                .ifPresent(keyword -> keyword.dateFormatKey()
                        .filter(key -> !raw.dateFormats().containsKey(key))
                        .ifPresent(key -> {
                            throw MappingGenerationException.of(MappingGenerationViolationRule.MISSING_DATE_FORMAT,
                                    templatePath, templatePath, keyword.name(), key);
                        })));
    }
}
