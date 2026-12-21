package com.joshsoftware.templateDrivenDocumentService.service.admin;

import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.DryRunResponseDTO;
import tools.jackson.databind.JsonNode;

// Preview (PDF) and dry-run (mapped data + contract violations) of a draft or a published version,
// from a sample payload. Nothing is stored and no job is created. The payload is never logged.
public interface TemplatePreviewService {

    // Needs all three parts PASS, else 422 PREVIEW_FAILED
    byte[] previewDraft(String draftId, JsonNode payload);

    DryRunResponseDTO dryRunDraft(String draftId, JsonNode payload);

    byte[] previewVersion(String templateId, int version, JsonNode payload);

    DryRunResponseDTO dryRunVersion(String templateId, int version, JsonNode payload);
}
