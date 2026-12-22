package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.rule;

import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.MappingGenerationViolationRule;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.MappingGenerationException;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.FieldMappingPair;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.FromSelectMapWriter;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.TransformLevelBuilder;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.util.PathUtils;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;

// Rule : template name[].… loops over one bank array; the template's first [] reads the bank's first []
public final class ArrayLoopRule {

    private ArrayLoopRule() {
    }

    public static ObjectNode apply(TransformLevelBuilder levelBuilder, String loopFieldName,
                                   List<FieldMappingPair> loopPairs, String loopPath) {
        List<FieldMappingPair> itemPairs =
                FieldMappingPair.stripTemplate(loopPairs, loopFieldName + PathUtils.LIST + ".");
        String itemPathPrefix = loopPath + PathUtils.LIST + ".";
        String bankArrayPath = null;
        for (int index = 0; index < loopPairs.size(); index++) {
            FieldMappingPair loopPair = loopPairs.get(index);
            if (loopPair.isKeyword()) {
                continue;
            }
            //a loop field must come from inside the loop's bank array
            if (PathUtils.lists(loopPair.bank()) == 0) {
                throw violation(MappingGenerationViolationRule.LOOP_FIELD_OUTSIDE_ARRAY, loopPair.field());
            }
            if (levelBuilder.extraLists(loopPair, itemPairs.get(index), itemPathPrefix) != 1) {
                throw violation(MappingGenerationViolationRule.LIST_COUNT_MISMATCH, loopPair.field());
            }
            String pairBankArrayPath = PathUtils.beforeFirstList(loopPair.bank());
            if (bankArrayPath != null && !bankArrayPath.equals(pairBankArrayPath)) {
                throw violation(MappingGenerationViolationRule.LOOP_FIELD_OUTSIDE_ARRAY, loopPair.field());
            }
            bankArrayPath = pairBankArrayPath;
        }
        if (bankArrayPath == null) {
            throw violation(MappingGenerationViolationRule.NO_BANK_SOURCE, loopPath);
        }
        List<FieldMappingPair> itemPairsInsideBankArray =
                FieldMappingPair.stripBank(itemPairs, bankArrayPath + PathUtils.LIST + ".");
        ObjectNode itemMap = levelBuilder.build(itemPairsInsideBankArray, itemPathPrefix);
        return FromSelectMapWriter.of(bankArrayPath, null, itemMap);
    }

    private static MappingGenerationException violation(MappingGenerationViolationRule rule, String templatePath) {
        return MappingGenerationException.of(rule, templatePath, templatePath);
    }
}
