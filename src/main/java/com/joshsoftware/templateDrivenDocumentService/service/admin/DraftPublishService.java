package com.joshsoftware.templateDrivenDocumentService.service.admin;

import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.PublishResultResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminPrincipal;

// Publish (Template Admin LLD v2 §4.4): APPROVED draft -> new ACTIVE active_templates version, in one transaction.
public interface DraftPublishService {

    PublishResultResponseDTO publish(String draftId, AdminPrincipal publisher);
}
