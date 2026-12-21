package com.joshsoftware.templateDrivenDocumentService.controller.admin;

import com.joshsoftware.templateDrivenDocumentService.constants.AdminConstants;
import com.joshsoftware.templateDrivenDocumentService.dto.ApiResponse;
import com.joshsoftware.templateDrivenDocumentService.dto.PageResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.PreviewRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.DryRunResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.TemplateDetailResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.TemplateSummaryResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.TemplateVersionResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.TemplateVersionSummaryDTO;
import com.joshsoftware.templateDrivenDocumentService.enums.ActiveTemplateStatus;
import com.joshsoftware.templateDrivenDocumentService.enums.AdminRole;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminPrincipal;
import com.joshsoftware.templateDrivenDocumentService.security.admin.RequiresRole;
import com.joshsoftware.templateDrivenDocumentService.service.admin.TemplatePreviewService;
import com.joshsoftware.templateDrivenDocumentService.service.admin.TemplateQueryService;
import com.joshsoftware.templateDrivenDocumentService.service.admin.TemplateStatusService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Published templates: list, versions, export, preview, and activate / deactivate (Template Admin LLD v2 §4.5, §5).
@Slf4j
@RestController
@RequestMapping(AdminConstants.ADMIN_BASE_PATH + "/templates")
@RequiredArgsConstructor
public class TemplateController {

    private final TemplateQueryService templateQueryService;
    private final TemplateStatusService templateStatusService;
    private final TemplatePreviewService templatePreviewService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponseDTO<TemplateSummaryResponseDTO>>> listTemplates(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) ActiveTemplateStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Templates", templateQueryService.list(query, status, page, size)));
    }

    @GetMapping("/{templateId}")
    public ResponseEntity<ApiResponse<TemplateDetailResponseDTO>> getTemplate(@PathVariable String templateId) {
        return ResponseEntity.ok(ApiResponse.success("Template", templateQueryService.detail(templateId)));
    }

    @GetMapping("/{templateId}/versions/{version}")
    public ResponseEntity<ApiResponse<TemplateVersionResponseDTO>> getVersion(@PathVariable String templateId,
                                                                              @PathVariable int version) {
        return ResponseEntity.ok(ApiResponse.success("Template version",
                templateQueryService.version(templateId, version)));
    }

    @GetMapping("/{templateId}/versions/{version}/export")
    public ResponseEntity<byte[]> exportVersion(@PathVariable String templateId, @PathVariable int version) {
        log.info("[TemplateController#exportVersion] templateId={} version={}", templateId, version);
        TemplateQueryService.TemplateExport export = templateQueryService.export(templateId, version);
        return AdminResponses.zip(export.content(), export.fileName());
    }

    @PostMapping("/{templateId}/versions/{version}/preview")
    @RequiresRole({AdminRole.MAKER, AdminRole.CHECKER})
    public ResponseEntity<byte[]> previewVersion(@PathVariable String templateId, @PathVariable int version,
                                                 @Valid @RequestBody PreviewRequestDTO request) {
        log.info("[TemplateController#previewVersion] start templateId={} version={}", templateId, version);
        byte[] pdf = templatePreviewService.previewVersion(templateId, version, request.getPayload());
        log.info("[TemplateController#previewVersion] end templateId={} version={} bytes={}",
                templateId, version, pdf.length);
        return AdminResponses.pdf(pdf, "%s-v%d-preview.pdf".formatted(templateId, version));
    }

    @PostMapping("/{templateId}/versions/{version}/dry-run")
    public ResponseEntity<ApiResponse<DryRunResponseDTO>> dryRunVersion(@PathVariable String templateId,
                                                                        @PathVariable int version,
                                                                        @Valid @RequestBody PreviewRequestDTO request) {
        return ResponseEntity.ok(ApiResponse.success("Dry run",
                templatePreviewService.dryRunVersion(templateId, version, request.getPayload())));
    }

    @PostMapping("/{templateId}/versions/{version}/activate")
    @RequiresRole(AdminRole.CHECKER)
    public ResponseEntity<ApiResponse<TemplateVersionSummaryDTO>> activateVersion(@PathVariable String templateId,
                                                                                  @PathVariable int version,
                                                                                  AdminPrincipal principal) {
        log.info("[TemplateController#activateVersion] start templateId={} version={}", templateId, version);
        TemplateVersionSummaryDTO result = templateStatusService.activate(templateId, version, principal);
        log.info("[TemplateController#activateVersion] end templateId={} version={} status={}",
                templateId, version, result.status());
        return ResponseEntity.ok(ApiResponse.success("Template version activated", result));
    }

    @PostMapping("/{templateId}/versions/{version}/deactivate")
    @RequiresRole(AdminRole.CHECKER)
    public ResponseEntity<ApiResponse<TemplateVersionSummaryDTO>> deactivateVersion(@PathVariable String templateId,
                                                                                    @PathVariable int version,
                                                                                    AdminPrincipal principal) {
        log.info("[TemplateController#deactivateVersion] start templateId={} version={}", templateId, version);
        TemplateVersionSummaryDTO result = templateStatusService.deactivate(templateId, version, principal);
        log.info("[TemplateController#deactivateVersion] end templateId={} version={} status={}",
                templateId, version, result.status());
        return ResponseEntity.ok(ApiResponse.success("Template version deactivated", result));
    }
}
