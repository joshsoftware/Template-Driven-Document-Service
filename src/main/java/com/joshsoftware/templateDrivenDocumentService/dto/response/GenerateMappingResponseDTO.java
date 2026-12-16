package com.joshsoftware.templateDrivenDocumentService.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import tools.jackson.databind.JsonNode;

// Data of POST /api/v1/builder/generate: the generated mapping.json, ready for the engine
@Getter
@Builder
@AllArgsConstructor
public class GenerateMappingResponseDTO {

    // { "dateFormats"?: {...}, "transform": {...} }
    private JsonNode mapping;
}
