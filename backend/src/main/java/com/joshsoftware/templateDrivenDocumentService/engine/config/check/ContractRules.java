package com.joshsoftware.templateDrivenDocumentService.engine.config.check;

import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.ContractField;
import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.DateFormats;
import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.FieldType;
import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.MappingDefinition;
import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.MappingRule;
import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.MappingRule.ListOf;
import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.MappingRule.NullValue;
import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.MappingRule.Path;
import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.MappingRule.PickOne;
import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.MappingRule.SystemCall;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static com.joshsoftware.templateDrivenDocumentService.engine.config.check.MappingRules.fieldName;

// CONTRACT step: the mapping against the contract, the check Stage 1 §5.2 left for upload time.
// Each of these would otherwise fail on every request, so they are errors.
final class ContractRules {

    private ContractRules() {
    }

    static List<CheckIssue> check(MappingDefinition mapping, Map<String, ContractField> contract) {
        List<CheckIssue> issues = new ArrayList<>();
        walk(mapping.rules(), contract, "", issues);
        checkDates(contract, mapping.dateFormats(), "", issues);
        return issues;
    }

    // rules and fields are the same level: top level, or inside one list / pick-one form
    private static void walk(Map<String, MappingRule> rules, Map<String, ContractField> fields, String parent,
                             List<CheckIssue> issues) {
        rules.forEach((key, rule) -> {
            String name = fieldName(parent, key);
            ContractField field = fields.get(key);
            if (field == null) {
                issues.add(CheckIssue.of(Rule.MAPPING_NOT_IN_CONTRACT, name,
                        "transform key '%s' is not a contract field".formatted(name)));
                return;
            }
            switch (rule) {
                case ListOf list -> {
                    if (isArrayOfObject(field)) {
                        walk(list.map(), field.items().fields(), name, issues);
                    } else {
                        issues.add(shapeMismatch(name, "the list form {from, map} needs an array of object field", field));
                    }
                }
                case PickOne pick -> {
                    if (field.type() == FieldType.OBJECT) {
                        walk(pick.map(), field.fields(), name, issues);
                    } else {
                        issues.add(shapeMismatch(name, "the pick-one form {from, select, map} needs an object field", field));
                    }
                }
                case Path path -> {
                    if (field.type() == FieldType.OBJECT || isArrayOfObject(field)) {
                        issues.add(shapeMismatch(name, "a plain path cannot fill this field: use the list or pick-one form", field));
                    }
                }
                case NullValue none -> {
                    if (field.required()) {
                        issues.add(CheckIssue.of(Rule.REQUIRED_NOT_MAPPED, name,
                                "required contract field '%s' is mapped to null".formatted(name)));
                    }
                }
                case SystemCall call -> {
                }
            }
        });
        fields.forEach((key, field) -> {
            if (field.required() && !rules.containsKey(key)) {
                String name = fieldName(parent, key);
                issues.add(CheckIssue.of(Rule.REQUIRED_NOT_MAPPED, name,
                        "required contract field '%s' has no mapping".formatted(name)));
            }
        });
    }

    // Every DATE / DATETIME field needs its dateFormats pattern, mapped or not (same rule as DocumentDefinition)
    private static void checkDates(Map<String, ContractField> fields, DateFormats formats, String parent,
                                   List<CheckIssue> issues) {
        fields.forEach((key, field) -> checkDate(field, formats, fieldName(parent, key), issues));
    }

    private static void checkDate(ContractField field, DateFormats formats, String name, List<CheckIssue> issues) {
        if (field.type() == FieldType.DATE && formats.date() == null) {
            issues.add(CheckIssue.of(Rule.CONTRACT_SHAPE_MISMATCH, name,
                    "date field '%s' needs dateFormats.date in the mapping".formatted(name)));
        }
        if (field.type() == FieldType.DATETIME && formats.datetime() == null) {
            issues.add(CheckIssue.of(Rule.CONTRACT_SHAPE_MISMATCH, name,
                    "datetime field '%s' needs dateFormats.datetime in the mapping".formatted(name)));
        }
        checkDates(field.fields(), formats, name, issues);
        if (field.items() != null) {
            checkDate(field.items(), formats, name, issues);
        }
    }

    private static boolean isArrayOfObject(ContractField field) {
        return field.type() == FieldType.ARRAY && field.items().type() == FieldType.OBJECT;
    }

    private static CheckIssue shapeMismatch(String name, String problem, ContractField field) {
        return CheckIssue.of(Rule.CONTRACT_SHAPE_MISMATCH, name,
                "%s; contract field '%s' is %s".formatted(problem, name, describe(field)));
    }

    // "string", "object", "array of object", "array of array of number"
    private static String describe(ContractField field) {
        String type = field.type().name().toLowerCase(Locale.ROOT);
        return field.type() == FieldType.ARRAY ? "array of " + describe(field.items()) : type;
    }
}
