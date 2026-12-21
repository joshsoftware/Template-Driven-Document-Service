package com.joshsoftware.templateDrivenDocumentService.dto.response.admin;

import com.joshsoftware.templateDrivenDocumentService.dto.ViolationDTO;
import tools.jackson.databind.JsonNode;

import java.util.List;

// What the mapping makes of the sample payload, and the contract violations it would cause.
public record DryRunResponseDTO(JsonNode mapped, List<ViolationDTO> violations) {
}
