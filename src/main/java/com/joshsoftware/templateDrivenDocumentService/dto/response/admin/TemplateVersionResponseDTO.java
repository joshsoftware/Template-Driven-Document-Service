package com.joshsoftware.templateDrivenDocumentService.dto.response.admin;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.joshsoftware.templateDrivenDocumentService.enums.ActiveTemplateStatus;
import lombok.Builder;
import tools.jackson.databind.JsonNode;

import java.time.OffsetDateTime;
import java.util.UUID;

// One published version with its content, and who built, reviewed and published it (from the linked draft).
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TemplateVersionResponseDTO(
        UUID templateVersionId,
        String templateId,
        int version,
        String description,
        ActiveTemplateStatus status,
        String templateHtml,
        JsonNode mapping,
        JsonNode contract,
        OffsetDateTime createdAt,
        OffsetDateTime activatedAt,
        String activatedBy,
        OffsetDateTime deactivatedAt,
        String deactivatedBy,
        UUID draftId,
        SourceVersionDTO sourceVersion,
        String builtBy,
        String reviewedBy,
        OffsetDateTime reviewedAt,
        String publishedBy,
        OffsetDateTime publishedAt) {
}
