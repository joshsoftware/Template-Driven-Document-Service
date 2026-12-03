package com.joshsoftware.templateDrivenDocumentService.engine.config.check;

import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.MappingRule;
import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.MappingRule.ListOf;
import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.MappingRule.Path;
import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.MappingRule.PickOne;
import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.PayloadPath;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// MAPPING step warnings: the mapping against the sample payload and the template data JSON.
// Both are the author's test data, so a mismatch is a hint, never a block.
final class MappingRules {

    private enum Shape { OBJECT, ARRAY, SCALAR }

    private MappingRules() {
    }

    // ---- PATH_NOT_IN_PAYLOAD ----

    static List<CheckIssue> pathsInPayload(Map<String, MappingRule> rules, JsonNode payload) {
        List<CheckIssue> issues = new ArrayList<>();
        walkPayload(rules, List.of(payload), "", issues);
        return issues;
    }

    // contexts: the payload parts these rules read from; inside a list form, every item.
    // A path is reported only if no item has it, so a field only some rows carry is fine.
    private static void walkPayload(Map<String, MappingRule> rules, List<JsonNode> contexts, String parent,
                                    List<CheckIssue> issues) {
        if (contexts.isEmpty()) {
            // An empty list in the sample payload: nothing to check the inner paths against
            return;
        }
        rules.forEach((key, rule) -> {
            String field = fieldName(parent, key);
            switch (rule) {
                case Path path -> {
                    if (!foundInAny(path.path(), contexts)) {
                        issues.add(notInPayload(field, "path", path.path()));
                    }
                }
                case ListOf list -> walkForm(list.from(), list.map(), contexts, field, issues);
                case PickOne pick -> walkForm(pick.from(), pick.map(), contexts, field, issues);
                default -> {
                }
            }
        });
    }

    private static void walkForm(PayloadPath from, Map<String, MappingRule> map, List<JsonNode> contexts,
                                 String field, List<CheckIssue> issues) {
        List<JsonNode> sources = contexts.stream().map(from::find).flatMap(Optional::stream).toList();
        if (sources.isEmpty()) {
            issues.add(notInPayload(field, "from path", from));
            return;
        }
        List<JsonNode> items = new ArrayList<>();
        for (JsonNode source : sources) {
            if (source.isArray()) {
                source.forEach(items::add);
            } else if (source.isObject()) {
                // A single object counts as a one-item list, as in the transform
                items.add(source);
            }
        }
        if (items.isEmpty() && sources.stream().noneMatch(JsonNode::isArray)) {
            issues.add(CheckIssue.of(Rule.PATH_NOT_IN_PAYLOAD, field,
                    "from path '%s' is not a list or object in the payload".formatted(from.text())));
            return;
        }
        walkPayload(map, items, field, issues);
    }

    private static boolean foundInAny(PayloadPath path, List<JsonNode> contexts) {
        return contexts.stream().anyMatch(context -> path.find(context).isPresent());
    }

    private static CheckIssue notInPayload(String field, String label, PayloadPath path) {
        return CheckIssue.of(Rule.PATH_NOT_IN_PAYLOAD, field,
                "%s '%s' is not in the payload".formatted(label, path.text()));
    }

    // ---- FIELD_NOT_MAPPED and SHAPE_MISMATCH ----

    // mapped: the transform's output for these rules; templateData: the JSON the template is designed against
    static List<CheckIssue> againstTemplateData(Map<String, MappingRule> rules, JsonNode mapped, JsonNode templateData) {
        List<CheckIssue> issues = new ArrayList<>();
        if (!templateData.isObject()) {
            issues.add(CheckIssue.of(Rule.SHAPE_MISMATCH, "templateData", "template data must be a JSON object"));
            return issues;
        }
        walkTemplateData(rules, mapped, templateData, "", issues);
        return issues;
    }

    private static void walkTemplateData(Map<String, MappingRule> rules, JsonNode mapped, JsonNode templateData,
                                         String parent, List<CheckIssue> issues) {
        templateData.properties().forEach(entry -> {
            String key = entry.getKey();
            String field = fieldName(parent, key);
            JsonNode expected = entry.getValue();
            MappingRule rule = rules.get(key);
            if (rule == null) {
                issues.add(CheckIssue.of(Rule.FIELD_NOT_MAPPED, field,
                        "template data key '%s' has no transform entry".formatted(field)));
                return;
            }
            JsonNode actual = mapped == null ? null : mapped.get(key);
            Shape want = shape(expected);
            Shape got = shape(actual);
            if (want != null && got != null && want != got) {
                issues.add(CheckIssue.of(Rule.SHAPE_MISMATCH, field,
                        "mapping gives %s, template data has %s".formatted(describe(got), describe(want))));
                return;
            }
            switch (rule) {
                case ListOf list when expected.isArray() ->
                        walkTemplateData(list.map(), firstObject(actual), mergedItems(expected), field, issues);
                case PickOne pick when expected.isObject() ->
                        walkTemplateData(pick.map(), objectOrNull(actual), expected, field, issues);
                // A plain path copies the payload part as it is, so there are no keys to compare below it
                default -> {
                }
            }
        });
    }

    // Every key any row of the template data uses, first value wins
    private static ObjectNode mergedItems(JsonNode array) {
        ObjectNode merged = JsonNodeFactory.instance.objectNode();
        array.forEach(item -> {
            if (item.isObject()) {
                item.properties().forEach(entry -> {
                    if (!merged.has(entry.getKey())) {
                        merged.set(entry.getKey(), entry.getValue());
                    }
                });
            }
        });
        return merged;
    }

    private static JsonNode firstObject(JsonNode node) {
        if (node == null || !node.isArray()) {
            return null;
        }
        for (JsonNode item : node) {
            if (item.isObject()) {
                return item;
            }
        }
        return null;
    }

    private static JsonNode objectOrNull(JsonNode node) {
        return node != null && node.isObject() ? node : null;
    }

    // null and missing fit any shape: the sample may simply not have the value
    private static Shape shape(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return null;
        }
        return node.isObject() ? Shape.OBJECT : node.isArray() ? Shape.ARRAY : Shape.SCALAR;
    }

    private static String describe(Shape shape) {
        return switch (shape) {
            case OBJECT -> "an object";
            case ARRAY -> "an array";
            case SCALAR -> "a single value";
        };
    }

    static String fieldName(String parent, String key) {
        return parent.isEmpty() ? key : parent + "." + key;
    }
}
