package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.structure;

import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.UploadException;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.UploadViolationRule;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.core.ObjectReadContext;
import tools.jackson.core.json.JsonFactory;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

// Turns a builder upload into its paths: object -> a.b, array of objects -> a[].b, array of values -> a
public final class StructureReader {

    public static final int MAX_DEPTH = 5;

    private static final JsonFactory JSON = JsonFactory.builder().build();
    private static final JsonNodeFactory NODES = JsonNodeFactory.instance;
    private static final Pattern CAMEL_CASE = Pattern.compile("[a-z][a-zA-Z0-9]*");
    // Same as a PayloadPath segment name
    private static final Pattern ADDRESSABLE = Pattern.compile("[^.\\[\\]\\s]+");

    private StructureReader() {
    }

    // Template fields are also checked against naming rules R1, R2, R5, R6 and R7; stops at the first broken rule
    public static List<StructureField> readFields(String json, UploadSource source) {
        JsonNode root = parseStrictly(json);
        if (!root.isObject()) {
            throw violation(UploadViolationRule.ROOT_NOT_OBJECT, null);
        }
        // R7 for the whole file; EMPTY_OBJECT would print a blank path
        if (source == UploadSource.TEMPLATE_FIELDS && root.isEmpty()) {
            throw violation(UploadViolationRule.NO_FIELDS, null);
        }
        Map<String, StructureField> fields = new LinkedHashMap<>();
        collectObjectFields(root, "", source, fields);
        return List.copyOf(fields.values());
    }

    // Token by token, so a duplicate key or deep nesting can name its path
    private static JsonNode parseStrictly(String json) {
        if (json == null || json.isBlank()) {
            throw violation(UploadViolationRule.EMPTY, null);
        }
        try (JsonParser parser = JSON.createParser(ObjectReadContext.empty(), json)) {
            JsonNode root = parseValue(parser, parser.nextToken(), "", 0);
            if (parser.nextToken() != null) {
                throw violation(UploadViolationRule.NOT_JSON, null);
            }
            return root;
        } catch (JacksonException e) {
            // The parser's message can quote the file, so it stays on the cause only
            throw new UploadException(UploadViolationRule.NOT_JSON, null, UploadViolationRule.NOT_JSON.message(), e);
        }
    }

    // depth = number of keys in path, so a.b.c.d.e is 5
    private static JsonNode parseValue(JsonParser parser, JsonToken token, String path, int depth) {
        if (token == null) {
            throw violation(UploadViolationRule.NOT_JSON, null);
        }
        return switch (token) {
            case START_OBJECT -> parseObject(parser, path, depth);
            case START_ARRAY -> parseArray(parser, path, depth);
            case VALUE_STRING -> NODES.stringNode(parser.getString());
            case VALUE_NUMBER_INT -> NODES.numberNode(parser.getBigIntegerValue());
            case VALUE_NUMBER_FLOAT -> NODES.numberNode(parser.getDecimalValue());
            case VALUE_TRUE, VALUE_FALSE -> NODES.booleanNode(token == JsonToken.VALUE_TRUE);
            case VALUE_NULL -> NODES.nullNode();
            default -> throw violation(UploadViolationRule.NOT_JSON, null);
        };
    }

    private static ObjectNode parseObject(JsonParser parser, String path, int depth) {
        ObjectNode object = NODES.objectNode();
        for (JsonToken token = parser.nextToken(); token != JsonToken.END_OBJECT; token = parser.nextToken()) {
            String key = parser.currentName();
            String keyPath = childPath(path, key);
            if (object.has(key)) {
                throw violation(UploadViolationRule.DUPLICATE_KEY, keyPath, keyPath);
            }
            if (depth + 1 > MAX_DEPTH) {
                throw violation(UploadViolationRule.TOO_DEEP, keyPath, keyPath, MAX_DEPTH);
            }
            object.set(key, parseValue(parser, parser.nextToken(), keyPath, depth + 1));
        }
        return object;
    }

    private static ArrayNode parseArray(JsonParser parser, String path, int depth) {
        ArrayNode array = NODES.arrayNode();
        for (JsonToken token = parser.nextToken(); token != JsonToken.END_ARRAY; token = parser.nextToken()) {
            array.add(parseValue(parser, token, path + "[]", depth));
        }
        return array;
    }

    private static void collectObjectFields(JsonNode object, String path, UploadSource source,
                                            Map<String, StructureField> fields) {
        if (source == UploadSource.TEMPLATE_FIELDS && object.isEmpty()) {
            throw violation(UploadViolationRule.EMPTY_OBJECT, path, path);
        }
        for (Map.Entry<String, JsonNode> entry : object.properties()) {
            String keyPath = childPath(path, entry.getKey());
            validateKeyName(entry.getKey(), path, keyPath, source);
            collectValueFields(entry.getValue(), keyPath, source, fields);
        }
    }

    private static void collectValueFields(JsonNode value, String path, UploadSource source,
                                           Map<String, StructureField> fields) {
        if (value.isObject()) {
            addField(fields, path, UploadFieldType.OBJECT, null);
            collectObjectFields(value, path, source, fields);
        } else if (value.isArray()) {
            collectArrayFields(value, path, source, fields);
        } else {
            addField(fields, path, UploadFieldType.VALUE, sampleValue(value, source));
        }
    }

    // Template fields: [] is a list of values, [ { ... } ] one object listing every key (R5, R6).
    // Sample: every object item is walked, so keys any item has are listed.
    private static void collectArrayFields(JsonNode array, String path, UploadSource source,
                                           Map<String, StructureField> fields) {
        List<JsonNode> objects = new ArrayList<>();
        array.forEach(item -> {
            if (item.isObject()) {
                objects.add(item);
            }
        });
        if (source == UploadSource.TEMPLATE_FIELDS && !array.isEmpty()) {
            if (objects.size() != array.size()) {
                throw violation(UploadViolationRule.ARRAY_OF_VALUES_NOT_EMPTY, path, path);
            }
            if (objects.size() > 1) {
                throw violation(UploadViolationRule.ARRAY_MANY_OBJECTS, path, path);
            }
        }
        if (objects.isEmpty()) {
            addField(fields, path, UploadFieldType.VALUE_ARRAY, firstSampleValue(array, source));
            return;
        }
        addField(fields, path, UploadFieldType.OBJECT_ARRAY, null);
        objects.forEach(item -> collectObjectFields(item, path + "[]", source, fields));
    }

    // R2 for template fields; sample keys only need to be addressable by a payload path
    private static void validateKeyName(String key, String parentPath, String keyPath, UploadSource source) {
        String named = parentPath.isEmpty() ? key : key + " in " + parentPath;
        if (source == UploadSource.SAMPLE_PAYLOAD) {
            if (!ADDRESSABLE.matcher(key).matches()) {
                throw violation(UploadViolationRule.KEY_NOT_ADDRESSABLE, keyPath, named);
            }
            return;
        }
        if (key.contains(".")) {
            throw violation(UploadViolationRule.KEY_HAS_DOT, keyPath, named);
        }
        if (key.contains("[") || key.contains("]")) {
            throw violation(UploadViolationRule.KEY_HAS_BRACKET, keyPath, named);
        }
        if (!CAMEL_CASE.matcher(key).matches()) {
            throw violation(UploadViolationRule.KEY_NOT_CAMEL_CASE, keyPath, named);
        }
    }

    // First type seen wins; a later item may still fill a missing sample value
    private static void addField(Map<String, StructureField> fields, String path, UploadFieldType fieldType,
                                 JsonNode sample) {
        StructureField existing = fields.get(path);
        if (existing == null
                || existing.sample() == null && sample != null && existing.fieldType() == fieldType) {
            fields.put(path, new StructureField(path, existing == null ? fieldType : existing.fieldType(), sample));
        }
    }

    // Template field values are blank by design (R4), so only the sample shows values
    private static JsonNode sampleValue(JsonNode value, UploadSource source) {
        return source == UploadSource.SAMPLE_PAYLOAD && !value.isNull() ? value : null;
    }

    private static JsonNode firstSampleValue(JsonNode array, UploadSource source) {
        for (JsonNode item : array) {
            JsonNode sample = item.isValueNode() ? sampleValue(item, source) : null;
            if (sample != null) {
                return sample;
            }
        }
        return null;
    }

    private static UploadException violation(UploadViolationRule rule, String field, Object... args) {
        return new UploadException(rule, field, rule.message(args));
    }

    private static String childPath(String parentPath, String key) {
        return parentPath.isEmpty() ? key : parentPath + "." + key;
    }
}
