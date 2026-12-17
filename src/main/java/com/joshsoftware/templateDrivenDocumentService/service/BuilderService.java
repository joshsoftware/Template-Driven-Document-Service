package com.joshsoftware.templateDrivenDocumentService.service;

import com.joshsoftware.templateDrivenDocumentService.dto.response.GenerateMappingResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.ParseResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.RawMapping;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.structure.UploadSource;

// Mapping builder steps that need no saved draft
public interface BuilderService {

    // Lists the paths of a template fields file or a sample payload; stateless, nothing is stored.
    // A broken file gives UploadException (400 INVALID_UPLOAD) naming the key.
    ParseResponseDTO parse(UploadSource source, String body);

    // Turns the designer's picks into mapping.json; stateless, nothing is stored.
    // Picks mapping.json cannot express give MappingGenerationException (400 INVALID_MAPPING) naming the field.
    GenerateMappingResponseDTO generate(RawMapping raw);
}
