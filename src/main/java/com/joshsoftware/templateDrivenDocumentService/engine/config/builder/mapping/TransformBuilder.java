package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping;

import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.rule.LoopRule;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.rule.OneObjectRule;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.rule.PickOneRule;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.rule.SingleValueRule;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.util.PathLists;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Builds one level of transform; the rules call build() again for the level inside them
public final class TransformBuilder {

    private final Map<String, Map<String, String>> filters;
    private final Set<String> usedFilters = new HashSet<>();

    public TransformBuilder(Map<String, Map<String, String>> filters) {
        this.filters = filters;
    }

    // Group by the first template segment, then rule A/B, C, D or E per group
    public ObjectNode build(List<FieldPair> pairs, String prefix) {
        ObjectNode out = JsonNodeFactory.instance.objectNode();
        for (Map.Entry<String, List<FieldPair>> group : groupByFirstSegment(pairs).entrySet()) {
            String name = group.getKey();
            List<FieldPair> members = group.getValue();
            String groupPath = prefix + name;
            switch (TemplateShape.of(name, members, groupPath)) {
                case SINGLE -> out.set(name, SingleValueRule.apply(members.getFirst()));
                case LOOP -> out.set(name, LoopRule.apply(this, name, members, groupPath));
                case OBJECT -> {
                    Map<String, String> filter = filters.get(groupPath);
                    if (filter != null) {
                        usedFilters.add(groupPath);
                        out.set(name, PickOneRule.apply(this, name, members, groupPath, filter));
                    } else {
                        out.set(name, OneObjectRule.apply(this, name, members, groupPath));
                    }
                }
            }
        }
        return out;
    }

    // Bank lists in a pick beyond what its inner template path needs
    public int extraLists(FieldPair pair, FieldPair innerPair, String innerPrefix) {
        return PathLists.lists(pair.bank())
                - PathLists.expectedLists(innerPair.template(), innerPrefix, filters.keySet());
    }

    public boolean isUsed(String filterPath) {
        return usedFilters.contains(filterPath);
    }

    private static Map<String, List<FieldPair>> groupByFirstSegment(List<FieldPair> pairs) {
        Map<String, List<FieldPair>> groups = new LinkedHashMap<>();
        for (FieldPair pair : pairs) {
            groups.computeIfAbsent(PathLists.firstSegment(pair.template()), key -> new ArrayList<>()).add(pair);
        }
        return groups;
    }
}
