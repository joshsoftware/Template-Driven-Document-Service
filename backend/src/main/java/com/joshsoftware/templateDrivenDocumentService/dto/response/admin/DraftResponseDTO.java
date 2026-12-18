package com.joshsoftware.templateDrivenDocumentService.dto.response.admin;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.joshsoftware.templateDrivenDocumentService.dto.CheckIssueDTO;
import com.joshsoftware.templateDrivenDocumentService.enums.DraftTemplateStage;
import com.joshsoftware.templateDrivenDocumentService.enums.DraftTemplateStatus;
import lombok.Builder;
import tools.jackson.databind.JsonNode;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

// A full draft: content, workflow state, verification and review trail.
// issues is only sent by calls that ran the checks (create, copy, save, submit).
// canReview says whether the caller may approve or reject it now.
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record DraftResponseDTO(
        UUID draftId,
        String templateId,
        String description,
        String templateHtml,
        JsonNode mapping,
        JsonNode contract,
        DraftTemplateStage stage,
        DraftTemplateStatus status,
        int lockVersion,
        VerificationDTO verification,
        SourceVersionDTO sourceVersion,
        // The version publishing would give it now (display only)
        Integer expectedVersion,
        String reviewComment,
        String createdBy,
        OffsetDateTime createdAt,
        String updatedBy,
        OffsetDateTime updatedAt,
        String submittedBy,
        OffsetDateTime submittedAt,
        String reviewedBy,
        OffsetDateTime reviewedAt,
        String publishedBy,
        OffsetDateTime publishedAt,
        Boolean canReview,
        List<CheckIssueDTO> issues) {
}
