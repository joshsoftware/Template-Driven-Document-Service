package com.joshsoftware.templateDrivenDocumentService.exception;

import com.joshsoftware.templateDrivenDocumentService.dto.CheckIssueDTO;
import com.joshsoftware.templateDrivenDocumentService.enums.ErrorCode;
import lombok.Getter;

import java.util.List;

// Submit, approve or publish while a part fails verification or the description is missing. Returns 422 with the issues.
@Getter
public class TemplateInvalidException extends AppException {

    private final List<CheckIssueDTO> issues;

    public TemplateInvalidException(String detail, List<CheckIssueDTO> issues) {
        super(ErrorCode.TEMPLATE_INVALID, detail);
        this.issues = List.copyOf(issues);
    }
}
