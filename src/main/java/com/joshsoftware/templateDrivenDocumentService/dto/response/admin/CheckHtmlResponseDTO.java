package com.joshsoftware.templateDrivenDocumentService.dto.response.admin;

import com.joshsoftware.templateDrivenDocumentService.dto.CheckIssueDTO;

import java.util.List;

// HTML rule results.
public record CheckHtmlResponseDTO(boolean pass, List<CheckIssueDTO> issues) {
}
