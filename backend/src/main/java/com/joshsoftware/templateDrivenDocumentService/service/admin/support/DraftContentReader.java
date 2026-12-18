package com.joshsoftware.templateDrivenDocumentService.service.admin.support;

import com.joshsoftware.templateDrivenDocumentService.config.AdminProperties;
import com.joshsoftware.templateDrivenDocumentService.exception.InvalidUploadException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;

// Checks the parts of a create or save request before any check runs (400 INVALID_UPLOAD):
// mapping and contract must be JSON objects, and no part may be over its size limit.
@Component
@RequiredArgsConstructor
public class DraftContentReader {

    private final AdminProperties properties;
    private final JsonMapper jsonMapper;

    public DraftContent read(String description, String templateHtml, JsonNode mapping, JsonNode contract) {
        String html = blankToNull(templateHtml);
        if (html != null && utf8Length(html) > properties.maxHtmlBytes()) {
            throw new InvalidUploadException("templateHtml is over %d bytes".formatted(properties.maxHtmlBytes()));
        }
        return new DraftContent(blankToNull(description), html, json(mapping, "mapping"), json(contract, "contract"));
    }

    // Serialises a JSON part; also used for builder requests
    public String json(JsonNode node, String part) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return null;
        }
        if (!node.isObject()) {
            throw new InvalidUploadException(part + " must be a JSON object");
        }
        String text = jsonMapper.writeValueAsString(node);
        if (utf8Length(text) > properties.maxJsonBytes()) {
            throw new InvalidUploadException("%s is over %d bytes".formatted(part, properties.maxJsonBytes()));
        }
        return text;
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text;
    }

    private static int utf8Length(String text) {
        return text.getBytes(StandardCharsets.UTF_8).length;
    }
}
