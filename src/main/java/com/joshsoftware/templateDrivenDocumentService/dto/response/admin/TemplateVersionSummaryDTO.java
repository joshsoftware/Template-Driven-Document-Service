package com.joshsoftware.templateDrivenDocumentService.dto.response.admin;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.joshsoftware.templateDrivenDocumentService.enums.ActiveTemplateStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

// Metadata of one published version (no content).
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TemplateVersionSummaryDTO(UUID templateVersionId, String templateId, int version, String description,
                                        ActiveTemplateStatus status, String createdBy, OffsetDateTime createdAt,
                                        OffsetDateTime activatedAt, String activatedBy,
                                        OffsetDateTime deactivatedAt, String deactivatedBy, UUID draftId) {
}
