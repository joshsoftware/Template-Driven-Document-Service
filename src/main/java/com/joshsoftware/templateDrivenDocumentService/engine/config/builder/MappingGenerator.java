package com.joshsoftware.templateDrivenDocumentService.engine.config.builder;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

// Pairs -> mapping.json (design §6). Decisions read only '.', '[]', the filters and the keyword enum, never names.
public final class MappingGenerator {

    private static final JsonNodeFactory NODES = JsonNodeFactory.instance;
    private static final String LIST = "[]";
    // Segments joined by '.', each may end in []; the last one is never a list
    private static final Pattern FIELD_PATH = Pattern.compile("([^.\\[\\]\\s]+(\\[])?\\.)*[^.\\[\\]\\s]+");

    private MappingGenerator() {
    }

    // Stops at the first pair mapping.json cannot express
    public static ObjectNode generate(RawMapping raw) {
        if (raw.fields().isEmpty()) {
            throw violation(GenerationViolationRule.NO_FIELDS, null);
        }
        List<Pair> pairs = new ArrayList<>();
        raw.fields().forEach((templatePath, bankValue) -> pairs.add(Pair.of(templatePath, bankValue)));

        Set<String> usedFilters = new HashSet<>();
        ObjectNode transform = build(pairs, "", raw.filters(), usedFilters);
        for (String filterKey : raw.filters().keySet()) {
            if (!usedFilters.contains(filterKey)) {
                throw violation(GenerationViolationRule.UNUSED_FILTER, filterKey, filterKey);
            }
        }

        ObjectNode mapping = NODES.objectNode();
        if (!raw.dateFormats().isEmpty()) {
            ObjectNode dateFormats = mapping.putObject("dateFormats");
            raw.dateFormats().forEach(dateFormats::put);
        }
        mapping.set("transform", transform);
        return mapping;
    }

    // One level: group by the first template segment, then rule A/B, C, D or E per group
    private static ObjectNode build(List<Pair> pairs, String prefix, Map<String, Map<String, String>> filters,
                                    Set<String> usedFilters) {
        ObjectNode out = NODES.objectNode();
        for (Map.Entry<String, List<Pair>> group : groupByFirstSegment(pairs).entrySet()) {
            String name = group.getKey();
            List<Pair> members = group.getValue();
            String groupPath = prefix + name;
            switch (shapeOf(name, members, groupPath)) {
                case SINGLE -> out.set(name, singleValue(members.getFirst()));
                case LOOP -> out.set(name, loop(name, members, groupPath, filters, usedFilters));
                case OBJECT -> out.set(name, object(name, members, groupPath, filters, usedFilters));
            }
        }
        return out;
    }

    // Rules A and B
    private static JsonNode singleValue(Pair pair) {
        if (pair.keyword().isPresent()) {
            return pair.keyword().get().mappingValue();
        }
        if (pair.bank().contains(LIST)) {
            throw violation(GenerationViolationRule.LIST_COUNT_MISMATCH, pair.field(), pair.field());
        }
        return NODES.stringNode(pair.bank());
    }

    // Rule C: the template's first [] reads the bank's first []
    private static ObjectNode loop(String name, List<Pair> members, String groupPath,
                                   Map<String, Map<String, String>> filters, Set<String> usedFilters) {
        List<Pair> inner = stripTemplate(members, name + LIST + ".");
        String innerPrefix = groupPath + LIST + ".";
        String from = null;
        for (int i = 0; i < members.size(); i++) {
            Pair pair = members.get(i);
            if (pair.keyword().isPresent()) {
                continue;
            }
            int extraLists = lists(pair.bank()) - expectedLists(inner.get(i).template(), innerPrefix, filters);
            if (lists(pair.bank()) == 0) {
                throw violation(GenerationViolationRule.LOOP_FIELD_OUTSIDE_ARRAY, pair.field(), pair.field());
            }
            if (extraLists != 1) {
                throw violation(GenerationViolationRule.LIST_COUNT_MISMATCH, pair.field(), pair.field());
            }
            String pairFrom = beforeFirstList(pair.bank());
            if (from != null && !from.equals(pairFrom)) {
                throw violation(GenerationViolationRule.LOOP_FIELD_OUTSIDE_ARRAY, pair.field(), pair.field());
            }
            from = pairFrom;
        }
        requireBankSource(from != null, groupPath);
        return form(from, null, build(stripBank(inner, from + LIST + "."), innerPrefix, filters, usedFilters));
    }

    // Rule D with a filter on this path, otherwise rule E
    private static ObjectNode object(String name, List<Pair> members, String groupPath,
                                     Map<String, Map<String, String>> filters, Set<String> usedFilters) {
        List<Pair> inner = stripTemplate(members, name + ".");
        String innerPrefix = groupPath + ".";
        Map<String, String> filter = filters.get(groupPath);
        if (filter != null) {
            usedFilters.add(groupPath);
        }
        String from = null;
        List<List<String>> parents = new ArrayList<>();
        for (int i = 0; i < members.size(); i++) {
            Pair pair = members.get(i);
            if (pair.keyword().isPresent()) {
                continue;
            }
            int extraLists = lists(pair.bank()) - expectedLists(inner.get(i).template(), innerPrefix, filters);
            if (filter != null) {
                if (extraLists == 0) {
                    throw violation(GenerationViolationRule.FILTER_ON_NON_LIST, groupPath, groupPath);
                }
                if (extraLists != 1) {
                    throw violation(GenerationViolationRule.LIST_COUNT_MISMATCH, pair.field(), pair.field());
                }
                String pairFrom = beforeFirstList(pair.bank());
                if (from != null && !from.equals(pairFrom)) {
                    throw violation(GenerationViolationRule.MIXED_BANK_PARENTS, groupPath, groupPath);
                }
                from = pairFrom;
            } else {
                if (extraLists > 0) {
                    throw violation(GenerationViolationRule.LIST_NEEDS_FILTER, groupPath, groupPath);
                }
                if (extraLists < 0) {
                    throw violation(GenerationViolationRule.LIST_COUNT_MISMATCH, pair.field(), pair.field());
                }
                parents.add(parentSegments(pair.bank()));
            }
        }
        if (filter != null) {
            requireBankSource(from != null, groupPath);
            ObjectNode map = build(stripBank(inner, from + LIST + "."), innerPrefix, filters, usedFilters);
            return form(from, filter, map);
        }
        requireBankSource(!parents.isEmpty(), groupPath);
        List<String> common = commonPrefix(parents);
        if (common.isEmpty()) {
            throw violation(GenerationViolationRule.MIXED_BANK_PARENTS, groupPath, groupPath);
        }
        String commonFrom = String.join(".", common);
        ObjectNode map = build(stripBank(inner, commonFrom + "."), innerPrefix, filters, usedFilters);
        // Rule E: select {} takes the one object, since the engine has no bare nested object (V4a, V4b)
        return form(commonFrom, Map.of(), map);
    }

    private static ObjectNode form(String from, Map<String, String> select, ObjectNode map) {
        ObjectNode form = NODES.objectNode();
        form.put("from", from);
        if (select != null) {
            ObjectNode selectNode = form.putObject("select");
            select.forEach(selectNode::put);
        }
        form.set("map", map);
        return form;
    }

    private static Map<String, List<Pair>> groupByFirstSegment(List<Pair> pairs) {
        Map<String, List<Pair>> groups = new LinkedHashMap<>();
        for (Pair pair : pairs) {
            groups.computeIfAbsent(firstSegment(pair.template()), key -> new ArrayList<>()).add(pair);
        }
        return groups;
    }

    // Every member of a group must agree: a value, a loop (name[].…) or an object (name.…)
    private static Shape shapeOf(String name, List<Pair> members, String groupPath) {
        Set<Shape> shapes = new HashSet<>();
        for (Pair pair : members) {
            String rest = pair.template().substring(name.length());
            shapes.add(rest.isEmpty() ? Shape.SINGLE : rest.startsWith(LIST) ? Shape.LOOP : Shape.OBJECT);
        }
        if (shapes.size() > 1 || (shapes.contains(Shape.SINGLE) && members.size() > 1)) {
            throw violation(GenerationViolationRule.TEMPLATE_PATH_CONFLICT, groupPath, groupPath);
        }
        return shapes.iterator().next();
    }

    private static void requireBankSource(boolean found, String groupPath) {
        if (!found) {
            throw violation(GenerationViolationRule.NO_BANK_SOURCE, groupPath, groupPath);
        }
    }

    private static List<Pair> stripTemplate(List<Pair> pairs, String head) {
        return pairs.stream().map(pair -> pair.withTemplate(pair.template().substring(head.length()))).toList();
    }

    // Keywords carry no bank path, so they pass through unchanged
    private static List<Pair> stripBank(List<Pair> pairs, String head) {
        return pairs.stream()
                .map(pair -> pair.keyword().isPresent() ? pair : pair.withBank(pair.bank().substring(head.length())))
                .toList();
    }

    private static String firstSegment(String path) {
        int end = path.length();
        int dot = path.indexOf('.');
        int list = path.indexOf('[');
        if (dot >= 0) {
            end = dot;
        }
        if (list >= 0 && list < end) {
            end = list;
        }
        return path.substring(0, end);
    }

    private static String beforeFirstList(String path) {
        return path.substring(0, path.indexOf(LIST));
    }

    // Object segments that hold the field: up to its first list (exclusive), minus the last segment
    private static List<String> parentSegments(String bank) {
        String head = bank.contains(LIST) ? beforeFirstList(bank) : bank;
        List<String> segments = Arrays.asList(head.split("\\."));
        return segments.subList(0, segments.size() - 1);
    }

    private static List<String> commonPrefix(List<List<String>> paths) {
        List<String> common = paths.getFirst();
        for (List<String> path : paths) {
            int i = 0;
            while (i < common.size() && i < path.size() && common.get(i).equals(path.get(i))) {
                i++;
            }
            common = common.subList(0, i);
        }
        return common;
    }

    // Bank lists a template path needs: one per [] and one per filtered object (a pick-one) on the way
    private static int expectedLists(String template, String prefix, Map<String, Map<String, String>> filters) {
        String[] segments = template.split("\\.");
        StringBuilder path = new StringBuilder(prefix);
        int count = 0;
        for (int i = 0; i < segments.length; i++) {
            path.append(segments[i]);
            boolean pickOne = i < segments.length - 1 && filters.containsKey(path.toString());
            if (segments[i].endsWith(LIST) || pickOne) {
                count++;
            }
            path.append('.');
        }
        return count;
    }

    private static int lists(String path) {
        return (path.length() - path.replace(LIST, "").length()) / LIST.length();
    }

    private static MappingGenerationException violation(GenerationViolationRule rule, String field, Object... args) {
        return new MappingGenerationException(rule, field, rule.message(args));
    }

    private enum Shape { SINGLE, LOOP, OBJECT }

    // template and bank are relative to the current level; field is the full template path for messages
    private record Pair(String template, String bank, Optional<MappingKeyword> keyword, String field) {

        static Pair of(String templatePath, String bankValue) {
            if (templatePath == null || !FIELD_PATH.matcher(templatePath).matches()) {
                throw violation(GenerationViolationRule.BAD_TEMPLATE_PATH, templatePath, templatePath);
            }
            Optional<MappingKeyword> keyword = MappingKeyword.find(bankValue);
            if (keyword.isEmpty() && (bankValue == null || !FIELD_PATH.matcher(bankValue).matches())) {
                throw violation(GenerationViolationRule.BAD_BANK_PATH, templatePath, templatePath);
            }
            return new Pair(templatePath, bankValue, keyword, templatePath);
        }

        Pair withTemplate(String relative) {
            return new Pair(relative, bank, keyword, field);
        }

        Pair withBank(String relative) {
            return new Pair(template, relative, keyword, field);
        }
    }
}
