package com.joshsoftware.templateDrivenDocumentService.engine.config.check;

import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.ContractField;
import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.DocumentDefinitionParser;
import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.MappingDefinition;
import com.joshsoftware.templateDrivenDocumentService.engine.common.exception.InvalidDefinitionException;
import com.joshsoftware.templateDrivenDocumentService.engine.common.mapping.PayloadTransformer;
import tools.jackson.databind.JsonNode;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

// Every check the template builder runs (Template Admin LLD §5.1). Returns issues, never throws on bad input:
// a broken template is the normal case while someone is building one.
// Mapping and contract are read by the same DocumentDefinitionParser the generate path uses,
// so the builder accepts exactly what generation will accept.
public final class TemplateChecker {

    // DocumentDefinition needs an id and version; the checks never look at them
    private static final UUID CHECK_ID = new UUID(0, 0);

    private final DocumentDefinitionParser parser;
    private final Clock clock;

    public TemplateChecker(DocumentDefinitionParser parser, Clock clock) {
        this.parser = Objects.requireNonNull(parser, "parser");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    // Step 2: HTML rules only
    public List<CheckIssue> checkHtml(String templateHtml) {
        return HtmlRules.check(templateHtml);
    }

    // Step 3: the mapping is valid, its paths exist in the sample payload and its output fits the template data.
    // templateData is optional; without it only INVALID_MAPPING and PATH_NOT_IN_PAYLOAD run.
    public List<CheckIssue> checkMapping(String mappingJson, JsonNode payload, JsonNode templateData) {
        Objects.requireNonNull(payload, "payload");
        MappingDefinition mapping;
        try {
            mapping = parser.parseMapping(mappingJson);
        } catch (InvalidDefinitionException e) {
            return List.of(CheckIssue.fromLoadError(Rule.INVALID_MAPPING, "mapping", e.getMessage()));
        }
        List<CheckIssue> issues = new ArrayList<>(MappingRules.pathsInPayload(mapping.rules(), payload));
        if (templateData != null) {
            issues.addAll(MappingRules.againstTemplateData(mapping.rules(), transform(mapping, payload), templateData));
        }
        return List.copyOf(issues);
    }

    // Step 4: the contract is valid and the mapping fills it
    public List<CheckIssue> checkContract(String mappingJson, String contractJson) {
        if (contractJson == null || contractJson.isBlank()) {
            return List.of(CheckIssue.of(Rule.CONTRACT_MISSING, "contract", "contract is missing"));
        }
        List<CheckIssue> issues = new ArrayList<>();
        MappingDefinition mapping = null;
        Map<String, ContractField> contract = null;
        try {
            mapping = parser.parseMapping(mappingJson);
        } catch (InvalidDefinitionException e) {
            issues.add(CheckIssue.fromLoadError(Rule.INVALID_MAPPING, "mapping", e.getMessage()));
        }
        try {
            contract = parser.parseContract(contractJson);
        } catch (InvalidDefinitionException e) {
            issues.add(CheckIssue.fromLoadError(Rule.INVALID_CONTRACT, "contract", e.getMessage()));
        }
        if (mapping != null && contract != null) {
            issues.addAll(ContractRules.check(mapping, contract));
        }
        return List.copyOf(issues);
    }

    // Save draft and activate: every rule that needs no test data, then the full load the generate path does
    public List<CheckIssue> checkAll(String templateHtml, String mappingJson, String contractJson) {
        List<CheckIssue> issues = new ArrayList<>(checkHtml(templateHtml));
        List<CheckIssue> definition = checkContract(mappingJson, contractJson);
        issues.addAll(definition);
        // Only when nothing above explains it, so one problem is not reported twice
        if (definition.stream().noneMatch(CheckIssue::isError)) {
            try {
                parser.parse(CHECK_ID, "check", 1, Objects.requireNonNullElse(templateHtml, ""),
                        contractJson, mappingJson);
            } catch (InvalidDefinitionException e) {
                issues.add(CheckIssue.fromLoadError(Rule.DEFINITION_INVALID, "definition", e.getMessage()));
            }
        }
        return List.copyOf(issues);
    }

    private JsonNode transform(MappingDefinition mapping, JsonNode payload) {
        return new PayloadTransformer(LocalDateTime.now(clock), mapping.dateFormats()).mapObject(mapping.rules(), payload);
    }
}
