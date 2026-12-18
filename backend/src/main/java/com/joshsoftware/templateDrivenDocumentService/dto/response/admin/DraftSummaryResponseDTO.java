package com.joshsoftware.templateDrivenDocumentService.dto.response.admin;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.joshsoftware.templateDrivenDocumentService.enums.DraftTemplateStage;
import com.joshsoftware.templateDrivenDocumentService.enums.DraftTemplateStatus;
import lombok.Builder;

import java.time.OffsetDateTime;
import java.util.UUID;

// One row of the drafts list (no content).
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record DraftSummaryResponseDTO(
        UUID draftId,
        String templateId,
        String description,
        DraftTemplateStage stage,
        DraftTemplateStatus status,
        VerificationDTO verification,
        SourceVersionDTO sourceVersion,
        String createdBy,
        String createdByName,
        String updatedBy,
        OffsetDateTime updatedAt,
        String submittedBy,
        OffsetDateTime submittedAt) {
}
