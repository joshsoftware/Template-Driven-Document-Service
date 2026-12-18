package com.joshsoftware.templateDrivenDocumentService.dto.response.admin;

import com.joshsoftware.templateDrivenDocumentService.enums.DraftTemplateStage;
import com.joshsoftware.templateDrivenDocumentService.enums.DraftTemplateStatus;

import java.util.UUID;

// Result of publishing a draft: the draft's final state and the new active version.
public record PublishResultResponseDTO(UUID draftId, DraftTemplateStage stage, DraftTemplateStatus status,
                                       String templateId, int version, UUID templateVersionId) {
}
