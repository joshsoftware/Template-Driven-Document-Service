package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.structure;

// What a path in an upload holds
public enum UploadFieldType {

    VALUE,
    OBJECT,
    // Walked as path[]; its keys are listed below it
    OBJECT_ARRAY,
    // A list of plain values, mapped as one field
    VALUE_ARRAY
}
