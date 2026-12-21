package com.joshsoftware.templateDrivenDocumentService.dto.request.admin;

import com.joshsoftware.templateDrivenDocumentService.annotation.NonEmptyJsonObject;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

// POST /admin/builder/mapping-preview: runs a mapping over a sample payload.
// templateData is optional: with it, the issues also say which keys are unmapped or differently shaped.
@Getter
@Setter
@NoArgsConstructor
public class MappingPreviewRequestDTO {

    @NotNull(message = "mapping is required")
    private JsonNode mapping;

    @NonEmptyJsonObject
    private JsonNode payload;

    private JsonNode templateData;
}
