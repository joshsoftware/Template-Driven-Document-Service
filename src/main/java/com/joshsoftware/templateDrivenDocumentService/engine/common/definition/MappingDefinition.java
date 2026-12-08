package com.joshsoftware.templateDrivenDocumentService.engine.common.definition;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

// mapping.json on its own, compiled: what the builder runs before a contract exists
public record MappingDefinition(DateFormats dateFormats, Map<String, MappingRule> rules) {

    public MappingDefinition {
        Objects.requireNonNull(dateFormats, "dateFormats");
        Objects.requireNonNull(rules, "rules");
        rules = Collections.unmodifiableMap(new LinkedHashMap<>(rules));
        MappingReader.checkDates(rules, dateFormats, "");
    }
}
