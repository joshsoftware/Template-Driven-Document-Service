package com.joshsoftware.templateDrivenDocumentService.dto.request.admin;

import com.joshsoftware.templateDrivenDocumentService.constants.AdminConstants;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

// POST /admin/drafts (Template Admin LLD v2 §4.3). Either new content (templateId required, the rest optional)
// or copyFrom alone; sending both is 400 INVALID_UPLOAD.
@Getter
@Setter
@NoArgsConstructor
public class CreateDraftRequestDTO {

    @Pattern(regexp = AdminConstants.TEMPLATE_ID_PATTERN, message = "templateId must be 1 to 64 letters or digits")
    private String templateId;

    @Size(max = 500, message = "description must be at most 500 characters")
    private String description;

    private String templateHtml;

    // mapping.json and contract.json; each must be a JSON object when present
    private JsonNode mapping;

    private JsonNode contract;

    @Valid
    private CopyFromRequestDTO copyFrom;

    public boolean hasContent() {
        return templateId != null || description != null || templateHtml != null || mapping != null || contract != null;
    }
}
