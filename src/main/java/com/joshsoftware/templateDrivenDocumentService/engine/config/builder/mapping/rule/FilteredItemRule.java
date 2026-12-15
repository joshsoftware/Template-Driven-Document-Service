package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.rule;

import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.MappingGenerationViolationRule;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.MappingGenerationException;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.FieldMappingPair;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.FromSelectMapWriter;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.TransformLevelBuilder;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.util.PathUtils;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;
import java.util.Map;

// Rule D: template object name.… takes the one item of a bank array that matches its filter
public final class FilteredItemRule {

    private FilteredItemRule() {
    }

    public static ObjectNode apply(TransformLevelBuilder builder, String name, List<FieldMappingPair> members,
                                   String groupPath, Map<String, String> filter) {
        List<FieldMappingPair> inner = FieldMappingPair.stripTemplate(members, name + ".");
        String innerPrefix = groupPath + ".";
        String from = null;
        for (int i = 0; i < members.size(); i++) {
            FieldMappingPair pair = members.get(i);
            if (pair.isKeyword()) {
                continue;
            }
            int extraLists = builder.extraLists(pair, inner.get(i), innerPrefix);
            if (extraLists == 0) {
                throw violation(MappingGenerationViolationRule.FILTER_ON_NON_LIST, groupPath);
            }
            if (extraLists != 1) {
                throw violation(MappingGenerationViolationRule.LIST_COUNT_MISMATCH, pair.field());
            }
            String pairFrom = PathUtils.beforeFirstList(pair.bank());
            // V4: every field from the same bank array
            if (from != null && !from.equals(pairFrom)) {
                throw violation(MappingGenerationViolationRule.MIXED_BANK_PARENTS, groupPath);
            }
            from = pairFrom;
        }
        if (from == null) {
            throw violation(MappingGenerationViolationRule.NO_BANK_SOURCE, groupPath);
        }
        ObjectNode map = builder.build(FieldMappingPair.stripBank(inner, from + PathUtils.LIST + "."), innerPrefix);
        return FromSelectMapWriter.of(from, filter, map);
    }

    private static MappingGenerationException violation(MappingGenerationViolationRule rule, String field) {
        return MappingGenerationException.of(rule, field, field);
    }
}
