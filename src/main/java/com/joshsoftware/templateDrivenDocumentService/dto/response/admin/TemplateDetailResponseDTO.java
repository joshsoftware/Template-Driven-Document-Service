package com.joshsoftware.templateDrivenDocumentService.dto.response.admin;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

// A template with every version (newest first) and its open drafts, oldest first.
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TemplateDetailResponseDTO(String templateId, String description, List<TemplateVersionSummaryDTO> versions,
                                        List<OpenDraftDTO> openDrafts) {
}
