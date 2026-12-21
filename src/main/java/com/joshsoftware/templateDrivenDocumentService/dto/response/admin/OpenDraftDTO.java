package com.joshsoftware.templateDrivenDocumentService.dto.response.admin;

import com.joshsoftware.templateDrivenDocumentService.enums.DraftTemplateStage;

import java.util.UUID;

// An open (unpublished) draft of a template, shown on template lists and details.
public record OpenDraftDTO(UUID draftId, DraftTemplateStage stage) {
}
