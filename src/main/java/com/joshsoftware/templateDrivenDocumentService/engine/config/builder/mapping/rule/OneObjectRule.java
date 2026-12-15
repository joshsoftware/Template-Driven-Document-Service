package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.rule;

import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.GenerationViolationRule;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.MappingGenerationException;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.FieldPair;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.MappingForm;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.TransformBuilder;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.util.PathLists;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// Rule E: template object name.… from one bank object; select {} because the engine has no bare nested object (V4a, V4b)
public final class OneObjectRule {

    private OneObjectRule() {
    }

    public static ObjectNode apply(TransformBuilder builder, String name, List<FieldPair> members, String groupPath) {
        List<FieldPair> inner = FieldPair.stripTemplate(members, name + ".");
        String innerPrefix = groupPath + ".";
        List<List<String>> parents = new ArrayList<>();
        for (int i = 0; i < members.size(); i++) {
            FieldPair pair = members.get(i);
            if (pair.isKeyword()) {
                continue;
            }
            int extraLists = builder.extraLists(pair, inner.get(i), innerPrefix);
            // A bank list needs a filter to say which item
            if (extraLists > 0) {
                throw violation(GenerationViolationRule.LIST_NEEDS_FILTER, groupPath);
            }
            if (extraLists < 0) {
                throw violation(GenerationViolationRule.LIST_COUNT_MISMATCH, pair.field());
            }
            parents.add(PathLists.parentSegments(pair.bank()));
        }
        if (parents.isEmpty()) {
            throw violation(GenerationViolationRule.NO_BANK_SOURCE, groupPath);
        }
        // V4: no shared bank object means the fields come from different parents
        List<String> common = PathLists.commonPrefix(parents);
        if (common.isEmpty()) {
            throw violation(GenerationViolationRule.MIXED_BANK_PARENTS, groupPath);
        }
        String from = String.join(".", common);
        ObjectNode map = builder.build(FieldPair.stripBank(inner, from + "."), innerPrefix);
        return MappingForm.of(from, Map.of(), map);
    }

    private static MappingGenerationException violation(GenerationViolationRule rule, String field) {
        return MappingGenerationException.of(rule, field, field);
    }
}
