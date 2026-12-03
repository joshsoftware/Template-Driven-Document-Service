package com.joshsoftware.templateDrivenDocumentService.engine.generator.definition;

import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.DocumentDefinition;
import com.joshsoftware.templateDrivenDocumentService.service.impl.DbDocumentDefinitionRegistry;

// Active definition for a template; see DbDocumentDefinitionRegistry for the DB-backed implementation
public interface DocumentDefinitionRegistry {

    // Throws when there is no ACTIVE version or its config is broken
    DocumentDefinition get(String templateId);
}
