package com.joshsoftware.templateDrivenDocumentService.service.admin;

import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.TemplateVersionSummaryDTO;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminPrincipal;

// Activate / deactivate a published version (Template Admin LLD v2 §4.5).
public interface TemplateStatusService {

    // INACTIVE -> ACTIVE; already ACTIVE is a no-op
    TemplateVersionSummaryDTO activate(String templateId, int version, AdminPrincipal actor);

    // ACTIVE -> INACTIVE; already INACTIVE is 409 INVALID_STATE_TRANSITION
    TemplateVersionSummaryDTO deactivate(String templateId, int version, AdminPrincipal actor);
}
