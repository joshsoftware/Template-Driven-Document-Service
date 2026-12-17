package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

// The designer's picks (design §5): template path -> bank path or keyword, plus filters and date patterns
public record RawMapping(Map<String, String> dateFormats,
                         Map<String, Map<String, String>> filters,
                         Map<String, String> fields) {

    // Missing blocks become empty; order is kept so mapping.json follows the order fields were picked
    public RawMapping {
        dateFormats = ordered(dateFormats);
        filters = ordered(filters);
        fields = ordered(fields);
    }

    private static <V> Map<String, V> ordered(Map<String, V> map) {
        return map == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(map));
    }
}
