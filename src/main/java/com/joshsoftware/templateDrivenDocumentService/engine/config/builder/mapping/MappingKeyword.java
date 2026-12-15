package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;

import java.util.Arrays;
import java.util.Optional;

// A pick that is not a bank path; each becomes the mapping.json value the engine already reads
public enum MappingKeyword {

    TODAY(JsonNodeFactory.instance.stringNode("system.today()")),
    NOW(JsonNodeFactory.instance.stringNode("system.now()")),
    EMPTY(JsonNodeFactory.instance.nullNode());

    private final JsonNode mappingValue;

    MappingKeyword(JsonNode mappingValue) {
        this.mappingValue = mappingValue;
    }

    public JsonNode mappingValue() {
        return mappingValue;
    }

    // Exact name only, so a bank key spelled differently stays a path
    public static Optional<MappingKeyword> find(String value) {
        return Arrays.stream(values()).filter(keyword -> keyword.name().equals(value)).findFirst();
    }
}
