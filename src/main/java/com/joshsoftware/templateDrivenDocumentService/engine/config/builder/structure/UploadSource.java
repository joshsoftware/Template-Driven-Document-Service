package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.structure;

// Which builder upload a file is: only template fields get the naming rules
public enum UploadSource {

    // The HTML template's blank data shape (design §4.1)
    TEMPLATE_FIELDS,
    // The bank's sample payload (design §4.2)
    SAMPLE_PAYLOAD
}
