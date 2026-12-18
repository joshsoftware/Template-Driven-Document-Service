package com.joshsoftware.templateDrivenDocumentService.enums;

// Status of a published template version (active_templates.status, type active_template_status).
// Names must stay the same as the database values.
public enum ActiveTemplateStatus {

    // Served by the generate API when a request names this version.
    ACTIVE,

    // Turned off. The generate API answers 404 CONFIG_NOT_FOUND for it.
    INACTIVE
}
