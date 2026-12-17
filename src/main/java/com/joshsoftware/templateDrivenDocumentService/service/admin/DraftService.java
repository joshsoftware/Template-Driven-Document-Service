package com.joshsoftware.templateDrivenDocumentService.service.admin;

import com.joshsoftware.templateDrivenDocumentService.dto.PageResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.CreateDraftRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.SaveDraftRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.DraftResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.DraftSummaryResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.enums.DraftTemplateStage;
import com.joshsoftware.templateDrivenDocumentService.enums.DraftTemplateStatus;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminPrincipal;

// Drafts: create (from content or a copy of an active version), save, discard, read (Template Admin LLD v2 §4.3).
public interface DraftService {

    // 409 DRAFT_EXISTS when the templateId already has an open draft; 404 TEMPLATE_NOT_FOUND for an unknown copyFrom
    DraftResponseDTO create(CreateDraftRequestDTO request, AdminPrincipal actor);

    DraftResponseDTO get(String draftId, AdminPrincipal caller);

    PageResponseDTO<DraftSummaryResponseDTO> list(DraftTemplateStage stage, DraftTemplateStatus status,
                                                  String templateId, String createdBy, int page, int size);

    // Only in IN_PROGRESS / REJECTED; 409 DRAFT_CHANGED on a stale lockVersion
    DraftResponseDTO save(String draftId, SaveDraftRequestDTO request, AdminPrincipal actor);

    // Hard delete, only in IN_PROGRESS / REJECTED
    void discard(String draftId, AdminPrincipal actor);
}
