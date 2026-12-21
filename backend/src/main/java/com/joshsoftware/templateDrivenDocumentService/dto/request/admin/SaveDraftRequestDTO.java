package com.joshsoftware.templateDrivenDocumentService.dto.request.admin;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

// PUT /admin/drafts/{draftId} (Template Admin LLD v2 §4.3). Sends the whole draft: a missing part is stored as NULL.
// No templateId: it is fixed once the draft exists.
@Getter
@Setter
@NoArgsConstructor
public class SaveDraftRequestDTO {

    @Size(max = 500, message = "description must be at most 500 characters")
    private String description;

    private String templateHtml;

    private JsonNode mapping;

    private JsonNode contract;

    // The lockVersion the client last read; a stale one is 409 DRAFT_CHANGED
    @NotNull(message = "lockVersion is required")
    private Integer lockVersion;
}
