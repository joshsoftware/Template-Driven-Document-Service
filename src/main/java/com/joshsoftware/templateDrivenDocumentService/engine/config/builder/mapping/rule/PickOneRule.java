package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.rule;

import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.GenerationViolationRule;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.MappingGenerationException;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.FieldPair;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.MappingForm;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.TransformBuilder;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.util.PathLists;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;
import java.util.Map;

// Rule D: template object name.… takes the one item of a bank array that matches its filter
public final class PickOneRule {

    private PickOneRule() {
    }

    public static ObjectNode apply(TransformBuilder builder, String name, List<FieldPair> members, String groupPath,
                                   Map<String, String> filter) {
        List<FieldPair> inner = FieldPair.stripTemplate(members, name + ".");
        String innerPrefix = groupPath + ".";
        String from = null;
        for (int i = 0; i < members.size(); i++) {
            FieldPair pair = members.get(i);
            if (pair.isKeyword()) {
                continue;
            }
            int extraLists = builder.extraLists(pair, inner.get(i), innerPrefix);
            if (extraLists == 0) {
                throw violation(GenerationViolationRule.FILTER_ON_NON_LIST, groupPath);
            }
            if (extraLists != 1) {
                throw violation(GenerationViolationRule.LIST_COUNT_MISMATCH, pair.field());
            }
            String pairFrom = PathLists.beforeFirstList(pair.bank());
            // V4: every field from the same bank array
            if (from != null && !from.equals(pairFrom)) {
                throw violation(GenerationViolationRule.MIXED_BANK_PARENTS, groupPath);
            }
            from = pairFrom;
        }
        if (from == null) {
            throw violation(GenerationViolationRule.NO_BANK_SOURCE, groupPath);
        }
        ObjectNode map = builder.build(FieldPair.stripBank(inner, from + PathLists.LIST + "."), innerPrefix);
        return MappingForm.of(from, filter, map);
    }

    private static MappingGenerationException violation(GenerationViolationRule rule, String field) {
        return MappingGenerationException.of(rule, field, field);
    }
}
