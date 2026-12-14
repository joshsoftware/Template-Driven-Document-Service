package com.joshsoftware.templateDrivenDocumentService.enums;

// Coarse view of a draft's stage (draft_templates.status, type draft_template_status).
// Always follows from the stage: see DraftTemplateStage. Names match the database values.
public enum DraftTemplateStatus {
    DRAFT,
    SAVED,
    ACTIVE
}
