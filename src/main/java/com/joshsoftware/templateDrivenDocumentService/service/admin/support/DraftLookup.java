package com.joshsoftware.templateDrivenDocumentService.service.admin.support;

import com.joshsoftware.templateDrivenDocumentService.entity.DraftTemplate;
import com.joshsoftware.templateDrivenDocumentService.enums.AdminRole;
import com.joshsoftware.templateDrivenDocumentService.enums.DraftTemplateStage;
import com.joshsoftware.templateDrivenDocumentService.exception.DraftNotFoundException;
import com.joshsoftware.templateDrivenDocumentService.repository.ActiveTemplateRepository;
import com.joshsoftware.templateDrivenDocumentService.repository.DraftTemplateRepository;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminPrincipal;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.SourceVersionDTO;
import com.joshsoftware.templateDrivenDocumentService.mapper.AdminDtoMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.UUID;

// Loads drafts by the id in the URL (a malformed id is the same 404 as an unknown one), and the small
// derived facts every draft response needs.
@Component
@RequiredArgsConstructor
public class DraftLookup {

    private final DraftTemplateRepository draftTemplateRepository;
    private final ActiveTemplateRepository activeTemplateRepository;

    public UUID parseId(String draftId) {
        try {
            return UUID.fromString(draftId);
        } catch (IllegalArgumentException e) {
            throw new DraftNotFoundException("<malformed>");
        }
    }

    public DraftTemplate find(String draftId) {
        UUID id = parseId(draftId);
        return draftTemplateRepository.findById(id).orElseThrow(() -> new DraftNotFoundException(id.toString()));
    }

    // Row lock (FOR UPDATE); call inside a transaction
    public DraftTemplate lock(String draftId) {
        UUID id = parseId(draftId);
        return draftTemplateRepository.lockById(id).orElseThrow(() -> new DraftNotFoundException(id.toString()));
    }

    // The version publishing would give the draft now; null once it is published. Open drafts of one
    // templateId all show the same number: each takes the next free version when it is published
    public Integer expectedVersion(DraftTemplate draft) {
        return draft.getStage() == DraftTemplateStage.PUBLISHED ? null
                : activeTemplateRepository.findHighestVersion(draft.getTemplateId()) + 1;
    }

    public SourceVersionDTO source(DraftTemplate draft) {
        return draft.getSourceTemplateVersionId() == null ? null
                : activeTemplateRepository.findById(draft.getSourceTemplateVersionId())
                .map(AdminDtoMapper::toSource).orElse(null);
    }

    // Maker-checker (LLD v2 §1.4): the creator, the submitter and the last editor may never review
    public static boolean isSelfReview(DraftTemplate draft, String username) {
        return Objects.equals(draft.getCreatedBy(), username)
                || Objects.equals(draft.getSubmittedBy(), username)
                || Objects.equals(draft.getUpdatedBy(), username);
    }

    public static boolean canReview(DraftTemplate draft, AdminPrincipal principal) {
        return draft.getStage() == DraftTemplateStage.IN_REVIEW
                && principal.hasRole(AdminRole.CHECKER)
                && !isSelfReview(draft, principal.username());
    }
}
