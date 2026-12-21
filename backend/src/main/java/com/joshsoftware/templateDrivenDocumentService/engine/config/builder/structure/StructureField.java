package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.structure;

import tools.jackson.databind.JsonNode;

import java.util.Objects;

// One path from an upload, e.g. transactions[].amount; sample is the first value seen, null when none
public record StructureField(String path, UploadFieldType fieldType, JsonNode sample) {

    public StructureField {
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(fieldType, "fieldType");
    }
}
