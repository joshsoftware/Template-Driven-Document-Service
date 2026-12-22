package com.joshsoftware.templateDrivenDocumentService.dto.response.admin;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

// One row of the template list: latest description, live versions and the open drafts, oldest first.
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TemplateSummaryResponseDTO(String templateId, String description, int latestVersion,
                                         List<Integer> activeVersions, List<OpenDraftDTO> openDrafts) {
}
