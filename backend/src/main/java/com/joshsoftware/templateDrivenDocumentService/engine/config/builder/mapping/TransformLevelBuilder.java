package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping;

import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.rule.ArrayLoopRule;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.rule.NestedObjectRule;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.rule.FilteredItemRule;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.rule.DirectValueRule;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.util.PathUtils;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Builds one level of transform; the rules call build() again for the level inside them
public final class TransformLevelBuilder {

    private final Map<String, Map<String, String>> filters;
    private final Set<String> usedFilters = new HashSet<>();

    public TransformLevelBuilder(Map<String, Map<String, String>> filters) {
        this.filters = filters;
    }

    // Group by the first template segment, then rule A/B, C, D or E per group
    public ObjectNode build(List<FieldMappingPair> pairs, String prefix) {
        ObjectNode out = JsonNodeFactory.instance.objectNode();
        for (Map.Entry<String, List<FieldMappingPair>> group : groupByFirstSegment(pairs).entrySet()) {
            String name = group.getKey();
            List<FieldMappingPair> members = group.getValue();
            String groupPath = prefix + name;
            switch (TemplateFieldShape.of(name, members, groupPath)) {
                case SINGLE -> out.set(name, DirectValueRule.apply(members.getFirst()));
                case LOOP -> out.set(name, ArrayLoopRule.apply(this, name, members, groupPath));
                case OBJECT -> {
                    Map<String, String> filter = filters.get(groupPath);
                    if (filter != null) {
                        usedFilters.add(groupPath);
                        out.set(name, FilteredItemRule.apply(this, name, members, groupPath, filter));
                    } else {
                        out.set(name, NestedObjectRule.apply(this, name, members, groupPath));
                    }
                }
            }
        }
        return out;
    }

    // Bank lists in a pick beyond what its inner template path needs
    public int extraLists(FieldMappingPair pair, FieldMappingPair innerPair, String innerPrefix) {
        return PathUtils.lists(pair.bank())
                - PathUtils.expectedLists(innerPair.template(), innerPrefix, filters.keySet());
    }

    public boolean isUsed(String filterPath) {
        return usedFilters.contains(filterPath);
    }

    private static Map<String, List<FieldMappingPair>> groupByFirstSegment(List<FieldMappingPair> pairs) {
        Map<String, List<FieldMappingPair>> groups = new LinkedHashMap<>();
        for (FieldMappingPair pair : pairs) {
            groups.computeIfAbsent(PathUtils.firstSegment(pair.template()), key -> new ArrayList<>()).add(pair);
        }
        return groups;
    }
}
