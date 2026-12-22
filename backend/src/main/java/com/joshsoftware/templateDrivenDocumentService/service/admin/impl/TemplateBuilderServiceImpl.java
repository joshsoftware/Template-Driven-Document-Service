package com.joshsoftware.templateDrivenDocumentService.service.admin.impl;

import com.joshsoftware.templateDrivenDocumentService.config.AdminProperties;
import com.joshsoftware.templateDrivenDocumentService.dto.CheckIssueDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.MappingPreviewRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.CheckHtmlResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.MappingPreviewResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.MappingPreview;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.MappingPreviewer;
import com.joshsoftware.templateDrivenDocumentService.engine.config.check.TemplateChecker;
import com.joshsoftware.templateDrivenDocumentService.exception.InvalidUploadException;
import com.joshsoftware.templateDrivenDocumentService.service.admin.TemplateBuilderService;
import com.joshsoftware.templateDrivenDocumentService.service.admin.support.DraftContentReader;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.List;

// Builder steps 2 and 3 with no draft (TemplateChecker.checkHtml, MappingPreviewer). Nothing is stored.
@Service
@RequiredArgsConstructor
public class TemplateBuilderServiceImpl implements TemplateBuilderService {

    private final TemplateChecker checker;
    private final MappingPreviewer previewer;
    private final DraftContentReader contentReader;
    private final AdminProperties properties;

    @Override
    public CheckHtmlResponseDTO checkHtml(String templateHtml) {
        if (templateHtml.getBytes(StandardCharsets.UTF_8).length > properties.maxHtmlBytes()) {
            throw new InvalidUploadException("templateHtml is over %d bytes".formatted(properties.maxHtmlBytes()));
        }
        List<CheckIssueDTO> issues = checker.checkHtml(templateHtml).stream().map(CheckIssueDTO::from).toList();
        return new CheckHtmlResponseDTO(issues.stream().noneMatch(CheckIssueDTO::isError), issues);
    }

    @Override
    public MappingPreviewResponseDTO mappingPreview(MappingPreviewRequestDTO request) {
        String mappingJson = contentReader.json(request.getMapping(), "mapping");
        if (request.getTemplateData() != null && !request.getTemplateData().isNull()
                && !request.getTemplateData().isObject()) {
            throw new InvalidUploadException("templateData must be a JSON object");
        }
        MappingPreview preview = previewer.preview(mappingJson, request.getPayload(),
                request.getTemplateData() == null || request.getTemplateData().isNull()
                        ? null : request.getTemplateData());
        return new MappingPreviewResponseDTO(preview.mapped(),
                preview.issues().stream().map(CheckIssueDTO::from).toList());
    }
}
