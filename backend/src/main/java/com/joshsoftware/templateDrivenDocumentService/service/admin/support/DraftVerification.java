package com.joshsoftware.templateDrivenDocumentService.service.admin.support;

import com.joshsoftware.templateDrivenDocumentService.dto.CheckIssueDTO;
import com.joshsoftware.templateDrivenDocumentService.entity.DraftTemplate;
import com.joshsoftware.templateDrivenDocumentService.enums.VerificationStatus;

import java.util.List;

// The three verification statuses of a draft's content and every issue found (Template Admin LLD v2 §3).
public record DraftVerification(VerificationStatus templateHtml, VerificationStatus mapping,
                                VerificationStatus contract, List<CheckIssueDTO> issues) {

    public DraftVerification {
        issues = List.copyOf(issues);
    }

    public boolean allPass() {
        return templateHtml == VerificationStatus.PASS && dataPartsPass();
    }

    // Mapping and contract: all a dry-run uses, since it never renders the HTML
    public boolean dataPartsPass() {
        return mapping == VerificationStatus.PASS && contract == VerificationStatus.PASS;
    }

    // Stores the statuses on the draft; the client never sets them
    public void applyTo(DraftTemplate draft) {
        draft.setTemplateHtmlVerificationStatus(templateHtml);
        draft.setMappingJsonVerificationStatus(mapping);
        draft.setContractJsonVerificationStatus(contract);
    }
}
