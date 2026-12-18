package com.joshsoftware.templateDrivenDocumentService.service.admin;

import com.joshsoftware.templateDrivenDocumentService.dto.PageResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.TemplateDetailResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.TemplateSummaryResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.TemplateVersionResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.enums.ActiveTemplateStatus;

// Read side of active templates (Template Admin LLD v2 §5).
public interface TemplateQueryService {

    PageResponseDTO<TemplateSummaryResponseDTO> list(String query, ActiveTemplateStatus status, int page, int size);

    TemplateDetailResponseDTO detail(String templateId);

    TemplateVersionResponseDTO version(String templateId, int version);

    // Zip of the version's template.html, mapping.json, contract.json and template.json (metadata)
    TemplateExport export(String templateId, int version);

    record TemplateExport(String fileName, byte[] content) {
    }
}
