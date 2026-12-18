package com.joshsoftware.templateDrivenDocumentService.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.structure.UploadFieldType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import tools.jackson.databind.JsonNode;

// One path found in a builder upload, for example transactions[].amount
@Getter
@Builder
@AllArgsConstructor
public class UploadFieldDTO {

    private String path;

    private UploadFieldType fieldType;

    // Sample payload only; template fields and containers have none
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private JsonNode sampleValue;
}
