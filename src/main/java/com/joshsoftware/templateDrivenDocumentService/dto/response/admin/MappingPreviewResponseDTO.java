package com.joshsoftware.templateDrivenDocumentService.dto.response.admin;

import com.joshsoftware.templateDrivenDocumentService.dto.CheckIssueDTO;
import tools.jackson.databind.JsonNode;

import java.util.List;

// Output of the mapping on the sample payload (null when the mapping is invalid) and its issues.
public record MappingPreviewResponseDTO(JsonNode mapped, List<CheckIssueDTO> issues) {
}
