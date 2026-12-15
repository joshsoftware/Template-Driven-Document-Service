package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.rule;

import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.MappingGenerationViolationRule;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.MappingGenerationException;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.FieldMappingPair;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.FromSelectMapWriter;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.TransformLevelBuilder;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.util.PathUtils;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;

// Rule C: template name[].… loops over one bank array; the template's first [] reads the bank's first []
public final class ArrayLoopRule {

    private ArrayLoopRule() {
    }

    public static ObjectNode apply(TransformLevelBuilder builder, String name, List<FieldMappingPair> members,
                                   String groupPath) {
        List<FieldMappingPair> inner = FieldMappingPair.stripTemplate(members, name + PathUtils.LIST + ".");
        String innerPrefix = groupPath + PathUtils.LIST + ".";
        String from = null;
        for (int i = 0; i < members.size(); i++) {
            FieldMappingPair pair = members.get(i);
            if (pair.isKeyword()) {
                continue;
            }
            // V3b: a loop field must come from inside the loop's bank array
            if (PathUtils.lists(pair.bank()) == 0) {
                throw violation(MappingGenerationViolationRule.LOOP_FIELD_OUTSIDE_ARRAY, pair.field());
            }
            if (builder.extraLists(pair, inner.get(i), innerPrefix) != 1) {
                throw violation(MappingGenerationViolationRule.LIST_COUNT_MISMATCH, pair.field());
            }
            String pairFrom = PathUtils.beforeFirstList(pair.bank());
            if (from != null && !from.equals(pairFrom)) {
                throw violation(MappingGenerationViolationRule.LOOP_FIELD_OUTSIDE_ARRAY, pair.field());
            }
            from = pairFrom;
        }
        if (from == null) {
            throw violation(MappingGenerationViolationRule.NO_BANK_SOURCE, groupPath);
        }
        ObjectNode map = builder.build(FieldMappingPair.stripBank(inner, from + PathUtils.LIST + "."), innerPrefix);
        return FromSelectMapWriter.of(from, null, map);
    }

    private static MappingGenerationException violation(MappingGenerationViolationRule rule, String field) {
        return MappingGenerationException.of(rule, field, field);
    }
}
