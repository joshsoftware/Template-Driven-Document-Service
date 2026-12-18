package com.joshsoftware.templateDrivenDocumentService.engine.config.builder;

import com.joshsoftware.templateDrivenDocumentService.engine.config.check.CheckIssue;
import tools.jackson.databind.JsonNode;

import java.util.List;

// What the mapping makes of the sample payload, and the MAPPING step issues.
// mapped is null when the mapping itself is invalid (see issues).
public record MappingPreview(JsonNode mapped, List<CheckIssue> issues) {

    public MappingPreview {
        issues = List.copyOf(issues);
    }
}
