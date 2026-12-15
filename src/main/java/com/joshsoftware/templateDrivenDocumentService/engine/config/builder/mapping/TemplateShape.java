package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping;

import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.GenerationViolationRule;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.MappingGenerationException;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.util.PathLists;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

// What a group of picks sharing a first segment is: a value, a loop (name[].…) or an object (name.…)
public enum TemplateShape {

    SINGLE,
    LOOP,
    OBJECT;

    // Every member must agree, and a value has exactly one pick
    public static TemplateShape of(String name, List<FieldPair> members, String groupPath) {
        Set<TemplateShape> shapes = EnumSet.noneOf(TemplateShape.class);
        for (FieldPair pair : members) {
            String rest = pair.template().substring(name.length());
            shapes.add(rest.isEmpty() ? SINGLE : rest.startsWith(PathLists.LIST) ? LOOP : OBJECT);
        }
        if (shapes.size() > 1 || (shapes.contains(SINGLE) && members.size() > 1)) {
            throw MappingGenerationException.of(GenerationViolationRule.TEMPLATE_PATH_CONFLICT, groupPath, groupPath);
        }
        return shapes.iterator().next();
    }
}
