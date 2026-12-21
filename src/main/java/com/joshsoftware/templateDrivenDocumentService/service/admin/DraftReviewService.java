package com.joshsoftware.templateDrivenDocumentService.service.admin;

import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.DraftResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminPrincipal;

// Submit, approve and reject (Template Admin LLD v2 §4.4). Approve and reject follow maker-checker (§1.4).
public interface DraftReviewService {

    // IN_PROGRESS -> IN_REVIEW (also after a reject). 422 TEMPLATE_INVALID when a part fails or the description is missing
    DraftResponseDTO submit(String draftId, int lockVersion, AdminPrincipal actor);

    // IN_REVIEW -> APPROVED. 403 SELF_REVIEW for the creator, submitter or last editor
    DraftResponseDTO approve(String draftId, String comment, AdminPrincipal reviewer);

    // IN_REVIEW -> IN_PROGRESS with a required comment (reject is an action, not a stage). Same self-review rule as approve
    DraftResponseDTO reject(String draftId, String comment, AdminPrincipal reviewer);
}
