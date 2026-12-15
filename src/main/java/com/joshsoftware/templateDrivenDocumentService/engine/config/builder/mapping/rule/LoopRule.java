package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.rule;

import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.GenerationViolationRule;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.MappingGenerationException;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.FieldPair;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.MappingForm;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.TransformBuilder;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.util.PathLists;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;

// Rule C: template name[].… loops over one bank array; the template's first [] reads the bank's first []
public final class LoopRule {

    private LoopRule() {
    }

    public static ObjectNode apply(TransformBuilder builder, String name, List<FieldPair> members, String groupPath) {
        List<FieldPair> inner = FieldPair.stripTemplate(members, name + PathLists.LIST + ".");
        String innerPrefix = groupPath + PathLists.LIST + ".";
        String from = null;
        for (int i = 0; i < members.size(); i++) {
            FieldPair pair = members.get(i);
            if (pair.isKeyword()) {
                continue;
            }
            // V3b: a loop field must come from inside the loop's bank array
            if (PathLists.lists(pair.bank()) == 0) {
                throw violation(GenerationViolationRule.LOOP_FIELD_OUTSIDE_ARRAY, pair.field());
            }
            if (builder.extraLists(pair, inner.get(i), innerPrefix) != 1) {
                throw violation(GenerationViolationRule.LIST_COUNT_MISMATCH, pair.field());
            }
            String pairFrom = PathLists.beforeFirstList(pair.bank());
            if (from != null && !from.equals(pairFrom)) {
                throw violation(GenerationViolationRule.LOOP_FIELD_OUTSIDE_ARRAY, pair.field());
            }
            from = pairFrom;
        }
        if (from == null) {
            throw violation(GenerationViolationRule.NO_BANK_SOURCE, groupPath);
        }
        ObjectNode map = builder.build(FieldPair.stripBank(inner, from + PathLists.LIST + "."), innerPrefix);
        return MappingForm.of(from, null, map);
    }

    private static MappingGenerationException violation(GenerationViolationRule rule, String field) {
        return MappingGenerationException.of(rule, field, field);
    }
}
