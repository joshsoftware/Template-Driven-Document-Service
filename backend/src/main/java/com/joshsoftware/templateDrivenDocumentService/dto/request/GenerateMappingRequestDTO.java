package com.joshsoftware.templateDrivenDocumentService.dto.request;

import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.RawMapping;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.LinkedHashMap;

// Request body for POST /api/v1/builder/generate: the designer's picks, checked by MappingGenerator, not here
@Getter
@Setter
@NoArgsConstructor
public class GenerateMappingRequestDTO {

    // Date patterns of the bank payload, e.g. date -> yyyyMMdd; optional
    private LinkedHashMap<String, String> dateFormats;

    // Full template path of an object -> { bankKey: value } choosing one item of a bank list; optional
    private LinkedHashMap<String, LinkedHashMap<String, String>> filters;

    // Template path -> bank path or keyword (TODAY, NOW, EMPTY), in the order the fields were picked
    private LinkedHashMap<String, String> fields;

    public RawMapping toRawMapping() {
        return new RawMapping(dateFormats, filters == null ? null : new LinkedHashMap<>(filters), fields);
    }
}
