package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping;

import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.MappingGenerationViolationRule;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.MappingGenerationException;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.util.PathUtils;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

// What a group of picks sharing a first segment is: a value, a loop (name[].…) or an object (name.…)
public enum TemplateFieldShape {

    SINGLE,
    LOOP,
    OBJECT;

    // Every member must agree, and a value has exactly one pick
    public static TemplateFieldShape of(String name, List<FieldMappingPair> members, String groupPath) {
        Set<TemplateFieldShape> shapes = EnumSet.noneOf(TemplateFieldShape.class);
        for (FieldMappingPair pair : members) {
            String rest = pair.template().substring(name.length());
            shapes.add(rest.isEmpty() ? SINGLE : rest.startsWith(PathUtils.LIST) ? LOOP : OBJECT);
        }
        if (shapes.size() > 1 || (shapes.contains(SINGLE) && members.size() > 1)) {
            throw MappingGenerationException.of(MappingGenerationViolationRule.TEMPLATE_PATH_CONFLICT,
                    groupPath, groupPath);
        }
        return shapes.iterator().next();
    }
}
