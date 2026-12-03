package com.joshsoftware.templateDrivenDocumentService.engine.common.definition;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// A checked payload path such as "A.B[0].C"; reading it never fails on missing data
public record PayloadPath(List<Segment> segments) {

    private static final Pattern SEGMENT = Pattern.compile("([^.\\[\\]\\s]+)((?:\\[\\d+])*)");
    private static final Pattern INDEX = Pattern.compile("\\[(\\d+)]");

    // "B[1][0]" -> name "B", indexes [1, 0]
    public record Segment(String name, List<Integer> indexes) {

        public Segment {
            indexes = List.copyOf(indexes);
        }
    }

    public PayloadPath {
        segments = List.copyOf(segments);
    }

    // label says which path is broken in the message: "bad path" or "bad from path"
    static PayloadPath parse(String path, String field, String label) {
        List<Segment> segments = new ArrayList<>();
        for (String part : path.split("\\.", -1)) {
            Matcher m = SEGMENT.matcher(part);
            if (!m.matches()) {
                throw MappingErrors.fail(field, "bad " + label);
            }
            segments.add(new Segment(m.group(1), indexes(m.group(2), field, label)));
        }
        return new PayloadPath(segments);
    }

    // Missing key, out-of-range index or a wrong-shaped node all give JSON null
    public JsonNode read(JsonNode root) {
        return find(root).orElseGet(JsonNodeFactory.instance::nullNode);
    }

    // Like read, but tells a missing path (empty) from one that holds JSON null
    public Optional<JsonNode> find(JsonNode root) {
        JsonNode node = root;
        for (Segment segment : segments) {
            node = node != null && node.isObject() ? node.get(segment.name()) : null;
            for (int index : segment.indexes()) {
                node = node == null ? null : at(node, index);
            }
        }
        return Optional.ofNullable(node);
    }

    // Back to the mapping.json form, e.g. "A.B[1][0].C"
    public String text() {
        StringBuilder out = new StringBuilder();
        for (Segment segment : segments) {
            if (!out.isEmpty()) {
                out.append('.');
            }
            out.append(segment.name());
            segment.indexes().forEach(index -> out.append('[').append(index).append(']'));
        }
        return out.toString();
    }

    // A single object counts as a one-item list, so [0] reads it
    private static JsonNode at(JsonNode node, int index) {
        if (node.isArray()) {
            return node.get(index);
        }
        return node.isObject() && index == 0 ? node : null;
    }

    private static List<Integer> indexes(String brackets, String field, String label) {
        List<Integer> indexes = new ArrayList<>();
        Matcher m = INDEX.matcher(brackets);
        while (m.find()) {
            try {
                indexes.add(Integer.parseInt(m.group(1)));
            } catch (NumberFormatException e) {
                throw MappingErrors.fail(field, "bad " + label, e);
            }
        }
        return indexes;
    }
}
