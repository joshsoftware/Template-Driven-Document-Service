package com.joshsoftware.templateDrivenDocumentService.exception;

import com.joshsoftware.templateDrivenDocumentService.enums.ErrorCode;
import lombok.Getter;

import java.util.UUID;

// The templateId already has an open (unpublished) draft. Returns 409 with that draft's id.
@Getter
public class DraftExistsException extends AppException {

    private final UUID draftId;

    public DraftExistsException(String templateId, UUID draftId) {
        super(ErrorCode.DRAFT_EXISTS, "Open draft exists templateId=%s draftId=%s".formatted(templateId, draftId));
        this.draftId = draftId;
    }
}
