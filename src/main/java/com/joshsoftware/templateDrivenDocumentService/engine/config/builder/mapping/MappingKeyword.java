package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;

import java.util.Arrays;
import java.util.Optional;

// A pick that is not a bank path; each becomes the mapping.json value the engine already reads
public enum MappingKeyword {

    TODAY(JsonNodeFactory.instance.stringNode("system.today()"), "date"),
    NOW(JsonNodeFactory.instance.stringNode("system.now()"), "datetime"),
    EMPTY(JsonNodeFactory.instance.nullNode(), null);

    private final JsonNode mappingValue;
    // dateFormats key the engine needs to print this value, or null when none is needed
    private final String dateFormatKey;

    MappingKeyword(JsonNode mappingValue, String dateFormatKey) {
        this.mappingValue = mappingValue;
        this.dateFormatKey = dateFormatKey;
    }

    public JsonNode mappingValue() {
        return mappingValue;
    }

    public Optional<String> dateFormatKey() {
        return Optional.ofNullable(dateFormatKey);
    }

    // Exact name only, so a bank key spelled differently stays a path
    public static Optional<MappingKeyword> find(String value) {
        return Arrays.stream(values()).filter(keyword -> keyword.name().equals(value)).findFirst();
    }
}
