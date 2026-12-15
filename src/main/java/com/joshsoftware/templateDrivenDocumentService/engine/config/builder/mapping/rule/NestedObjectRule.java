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

// Rule : template object name.… from one bank object.
// select {} because the engine has no bare nested object (V4a, V4b)
public final class NestedObjectRule {

    private NestedObjectRule() {
    }

    public static ObjectNode apply(TransformLevelBuilder levelBuilder, String objectFieldName,
                                   List<FieldMappingPair> objectPairs, String objectPath) {
        List<FieldMappingPair> fieldPairs = FieldMappingPair.stripTemplate(objectPairs, objectFieldName + ".");
        String fieldPathPrefix = objectPath + ".";
        List<List<String>> bankParentPaths = new ArrayList<>();
        for (int index = 0; index < objectPairs.size(); index++) {
            FieldMappingPair objectPair = objectPairs.get(index);
            if (objectPair.isKeyword()) {
                continue;
            }
            int extraLists = levelBuilder.extraLists(objectPair, fieldPairs.get(index), fieldPathPrefix);
            // A bank list needs a filter to say which item
            if (extraLists > 0) {
                throw violation(MappingGenerationViolationRule.LIST_NEEDS_FILTER, objectPath);
            }
            if (extraLists < 0) {
                throw violation(MappingGenerationViolationRule.LIST_COUNT_MISMATCH, objectPair.field());
            }
            bankParentPaths.add(PathUtils.parentSegments(objectPair.bank()));
        }
        if (bankParentPaths.isEmpty()) {
            throw violation(MappingGenerationViolationRule.NO_BANK_SOURCE, objectPath);
        }
        // no shared bank object means the fields come from different parents
        List<String> sharedBankParent = PathUtils.commonPrefix(bankParentPaths);
        if (sharedBankParent.isEmpty()) {
            throw violation(MappingGenerationViolationRule.MIXED_BANK_PARENTS, objectPath);
        }
        String bankObjectPath = String.join(".", sharedBankParent);
        List<FieldMappingPair> fieldPairsInsideBankObject =
                FieldMappingPair.stripBank(fieldPairs, bankObjectPath + ".");
        ObjectNode objectMap = levelBuilder.build(fieldPairsInsideBankObject, fieldPathPrefix);
        return FromSelectMapWriter.of(bankObjectPath, Map.of(), objectMap);
    }

    private static MappingGenerationException violation(MappingGenerationViolationRule rule, String templatePath) {
        return MappingGenerationException.of(rule, templatePath, templatePath);
    }
}
