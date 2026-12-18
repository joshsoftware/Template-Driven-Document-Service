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

// template object name.… takes the one item of a bank array that matches its filter
public final class FilteredItemRule {

    private FilteredItemRule() {
    }

    public static ObjectNode apply(TransformLevelBuilder levelBuilder, String objectFieldName,
                                   List<FieldMappingPair> objectPairs, String objectPath,
                                   Map<String, String> itemFilter) {
        List<FieldMappingPair> fieldPairs = FieldMappingPair.stripTemplate(objectPairs, objectFieldName + ".");
        String fieldPathPrefix = objectPath + ".";
        String bankArrayPath = null;
        for (int index = 0; index < objectPairs.size(); index++) {
            FieldMappingPair objectPair = objectPairs.get(index);
            if (objectPair.isKeyword()) {
                continue;
            }
            int extraLists = levelBuilder.extraLists(objectPair, fieldPairs.get(index), fieldPathPrefix);
            if (extraLists == 0) {
                throw violation(MappingGenerationViolationRule.FILTER_ON_NON_LIST, objectPath);
            }
            if (extraLists != 1) {
                throw violation(MappingGenerationViolationRule.LIST_COUNT_MISMATCH, objectPair.field());
            }
            String pairBankArrayPath = PathUtils.beforeFirstList(objectPair.bank());
            //every field from the same bank array
            if (bankArrayPath != null && !bankArrayPath.equals(pairBankArrayPath)) {
                throw violation(MappingGenerationViolationRule.MIXED_BANK_PARENTS, objectPath);
            }
            bankArrayPath = pairBankArrayPath;
        }
        if (bankArrayPath == null) {
            throw violation(MappingGenerationViolationRule.NO_BANK_SOURCE, objectPath);
        }
        List<FieldMappingPair> fieldPairsInsideBankItem =
                FieldMappingPair.stripBank(fieldPairs, bankArrayPath + PathUtils.LIST + ".");
        ObjectNode objectMap = levelBuilder.build(fieldPairsInsideBankItem, fieldPathPrefix);
        return FromSelectMapWriter.of(bankArrayPath, itemFilter, objectMap);
    }

    private static MappingGenerationException violation(MappingGenerationViolationRule rule, String templatePath) {
        return MappingGenerationException.of(rule, templatePath, templatePath);
    }
}
