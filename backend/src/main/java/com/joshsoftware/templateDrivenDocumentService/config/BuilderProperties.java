package com.joshsoftware.templateDrivenDocumentService.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.unit.DataSize;

// Settings for the mapping builder (tdds.builder.*)
@ConfigurationProperties(prefix = "tdds.builder")
public record BuilderProperties(
        // Largest template fields or sample payload file the builder reads
        @DefaultValue("1MB") DataSize maxUploadSize) {
}
