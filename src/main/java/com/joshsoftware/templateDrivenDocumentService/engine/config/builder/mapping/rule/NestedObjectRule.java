package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.rule;

import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.MappingGenerationViolationRule;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.MappingGenerationException;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.FieldMappingPair;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.FromSelectMapWriter;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.TransformLevelBuilder;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.util.PathUtils;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// Rule E: template object name.… from one bank object.
// select {} because the engine has no bare nested object (V4a, V4b)
public final class NestedObjectRule {

    private NestedObjectRule() {
    }

    public static ObjectNode apply(TransformLevelBuilder builder, String name, List<FieldMappingPair> members,
                                   String groupPath) {
        List<FieldMappingPair> inner = FieldMappingPair.stripTemplate(members, name + ".");
        String innerPrefix = groupPath + ".";
        List<List<String>> parents = new ArrayList<>();
        for (int i = 0; i < members.size(); i++) {
            FieldMappingPair pair = members.get(i);
            if (pair.isKeyword()) {
                continue;
            }
            int extraLists = builder.extraLists(pair, inner.get(i), innerPrefix);
            // A bank list needs a filter to say which item
            if (extraLists > 0) {
                throw violation(MappingGenerationViolationRule.LIST_NEEDS_FILTER, groupPath);
            }
            if (extraLists < 0) {
                throw violation(MappingGenerationViolationRule.LIST_COUNT_MISMATCH, pair.field());
            }
            parents.add(PathUtils.parentSegments(pair.bank()));
        }
        if (parents.isEmpty()) {
            throw violation(MappingGenerationViolationRule.NO_BANK_SOURCE, groupPath);
        }
        // V4: no shared bank object means the fields come from different parents
        List<String> common = PathUtils.commonPrefix(parents);
        if (common.isEmpty()) {
            throw violation(MappingGenerationViolationRule.MIXED_BANK_PARENTS, groupPath);
        }
        String from = String.join(".", common);
        ObjectNode map = builder.build(FieldMappingPair.stripBank(inner, from + "."), innerPrefix);
        return FromSelectMapWriter.of(from, Map.of(), map);
    }

    private static MappingGenerationException violation(MappingGenerationViolationRule rule, String field) {
        return MappingGenerationException.of(rule, field, field);
    }
}
