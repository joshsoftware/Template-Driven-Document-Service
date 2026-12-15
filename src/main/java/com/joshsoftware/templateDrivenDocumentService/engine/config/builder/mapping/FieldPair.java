package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping;

import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.GenerationViolationRule;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.MappingGenerationException;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.util.PathLists;

import java.util.List;

// One pick at the current level: template and bank are relative, field is the full template path for messages
public record FieldPair(String template, String bank, MappingKeyword keyword, String field) {

    // A keyword pick has no bank path
    public static FieldPair of(String templatePath, String bankValue) {
        if (!PathLists.isFieldPath(templatePath)) {
            throw MappingGenerationException.of(GenerationViolationRule.BAD_TEMPLATE_PATH, templatePath, templatePath);
        }
        MappingKeyword keyword = MappingKeyword.find(bankValue).orElse(null);
        if (keyword == null && !PathLists.isFieldPath(bankValue)) {
            throw MappingGenerationException.of(GenerationViolationRule.BAD_BANK_PATH, templatePath, templatePath);
        }
        return new FieldPair(templatePath, keyword == null ? bankValue : null, keyword, templatePath);
    }

    public boolean isKeyword() {
        return keyword != null;
    }

    // Drops the group's head ("name[]." or "name.") from every template path
    public static List<FieldPair> stripTemplate(List<FieldPair> pairs, String head) {
        return pairs.stream()
                .map(pair -> new FieldPair(pair.template.substring(head.length()), pair.bank, pair.keyword, pair.field))
                .toList();
    }

    // Drops the bank source ("from[]." or "from.") from every bank path; keywords pass through
    public static List<FieldPair> stripBank(List<FieldPair> pairs, String head) {
        return pairs.stream()
                .map(pair -> pair.isKeyword()
                        ? pair
                        : new FieldPair(pair.template, pair.bank.substring(head.length()), pair.keyword, pair.field))
                .toList();
    }
}
