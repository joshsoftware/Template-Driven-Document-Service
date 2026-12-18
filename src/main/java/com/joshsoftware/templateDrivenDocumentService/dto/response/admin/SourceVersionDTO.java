package com.joshsoftware.templateDrivenDocumentService.dto.response.admin;

// The active version a draft was copied from.
public record SourceVersionDTO(String templateId, int version) {
}
