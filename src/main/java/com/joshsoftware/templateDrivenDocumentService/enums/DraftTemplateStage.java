package com.joshsoftware.templateDrivenDocumentService.enums;

// Where a draft is in the review workflow (draft_templates.stage, type draft_template_stage).
// Each stage fixes the draft's status; ck_draft_templates_stage_status enforces the same pairs.
// Rejecting is an action, not a stage: a rejected draft goes from IN_REVIEW back to IN_PROGRESS
// with the checker's review_comment. Names match the database values.
public enum DraftTemplateStage {

    IN_PROGRESS(DraftTemplateStatus.DRAFT),
    IN_REVIEW(DraftTemplateStatus.DRAFT),
    APPROVED(DraftTemplateStatus.SAVED),
    PUBLISHED(DraftTemplateStatus.ACTIVE);

    private final DraftTemplateStatus status;

    DraftTemplateStage(DraftTemplateStatus status) {
        this.status = status;
    }

    public DraftTemplateStatus status() {
        return status;
    }

    // Content can be saved, submitted or discarded only in this stage
    public boolean isEditable() {
        return this == IN_PROGRESS;
    }
}
