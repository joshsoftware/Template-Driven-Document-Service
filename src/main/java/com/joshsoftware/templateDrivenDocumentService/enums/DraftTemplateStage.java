package com.joshsoftware.templateDrivenDocumentService.enums;

// Where a draft is in the review workflow (draft_templates.stage, type draft_template_stage).
// Each stage fixes the draft's status; ck_draft_templates_stage_status enforces the same pairs.
// Names match the database values.
public enum DraftTemplateStage {

    IN_PROGRESS(DraftTemplateStatus.DRAFT),
    IN_REVIEW(DraftTemplateStatus.DRAFT),
    REJECTED(DraftTemplateStatus.DRAFT),
    APPROVED(DraftTemplateStatus.SAVED),
    PUBLISHED(DraftTemplateStatus.ACTIVE);

    private final DraftTemplateStatus status;

    DraftTemplateStage(DraftTemplateStatus status) {
        this.status = status;
    }

    public DraftTemplateStatus status() {
        return status;
    }

    // Content can be saved, submitted or discarded only in these stages
    public boolean isEditable() {
        return this == IN_PROGRESS || this == REJECTED;
    }
}
