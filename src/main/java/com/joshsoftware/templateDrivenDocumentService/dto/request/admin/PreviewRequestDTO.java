package com.joshsoftware.templateDrivenDocumentService.dto.request.admin;

import com.joshsoftware.templateDrivenDocumentService.annotation.NonEmptyJsonObject;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

// Body of preview and dry-run: a sample payload, as a generate request would send it. Never logged.
@Getter
@Setter
@NoArgsConstructor
public class PreviewRequestDTO {

    @NonEmptyJsonObject
    private JsonNode payload;
}
