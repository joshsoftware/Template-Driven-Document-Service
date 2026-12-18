package com.joshsoftware.templateDrivenDocumentService.service.admin.support;

// A draft's editable content as it will be stored: JSON parts already serialised, blanks as null.
public record DraftContent(String description, String templateHtml, String mappingJson, String contractJson) {
}
