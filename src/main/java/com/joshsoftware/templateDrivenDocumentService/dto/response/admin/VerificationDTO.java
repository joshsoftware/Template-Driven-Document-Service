package com.joshsoftware.templateDrivenDocumentService.dto.response.admin;

import com.joshsoftware.templateDrivenDocumentService.enums.VerificationStatus;

// The three stored verification statuses of a draft (Template Admin LLD v2 §3).
public record VerificationDTO(VerificationStatus templateHtml, VerificationStatus mapping,
                              VerificationStatus contract) {
}
