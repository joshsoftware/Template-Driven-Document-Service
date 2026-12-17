package com.joshsoftware.templateDrivenDocumentService.service.admin;

import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.MappingPreviewRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.CheckHtmlResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.MappingPreviewResponseDTO;

// Builder checks with no draft: HTML rules, and a mapping run over a sample payload.
public interface TemplateBuilderService {

    CheckHtmlResponseDTO checkHtml(String templateHtml);

    MappingPreviewResponseDTO mappingPreview(MappingPreviewRequestDTO request);
}
