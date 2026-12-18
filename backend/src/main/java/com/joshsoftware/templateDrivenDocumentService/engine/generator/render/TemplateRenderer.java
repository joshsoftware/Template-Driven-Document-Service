package com.joshsoftware.templateDrivenDocumentService.engine.generator.render;

import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.DocumentDefinition;

import java.util.Map;

// Fills the definition's template with the typed model and returns XHTML for the PDF renderer
public interface TemplateRenderer {

    // Throws RenderException if the template cannot be processed
    String renderXhtml(DocumentDefinition def, Map<String, Object> model);
}
