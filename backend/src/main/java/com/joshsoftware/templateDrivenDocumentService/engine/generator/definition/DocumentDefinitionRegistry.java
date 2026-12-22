package com.joshsoftware.templateDrivenDocumentService.engine.generator.definition;

import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.DocumentDefinition;

// Definition of one published template version; DbDocumentDefinitionRegistry is the DB-backed implementation
public interface DocumentDefinitionRegistry {

    // Throws when the version doesn't exist, isn't ACTIVE, or its config is broken
    DocumentDefinition get(String templateId, int version);
}
