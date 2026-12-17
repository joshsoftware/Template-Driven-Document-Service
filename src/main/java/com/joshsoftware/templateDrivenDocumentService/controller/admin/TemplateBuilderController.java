package com.joshsoftware.templateDrivenDocumentService.controller.admin;

import com.joshsoftware.templateDrivenDocumentService.constants.AdminConstants;
import com.joshsoftware.templateDrivenDocumentService.dto.ApiResponse;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.CheckHtmlRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.MappingPreviewRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.CheckHtmlResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.MappingPreviewResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.service.admin.TemplateBuilderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Builder checks with no draft (steps 2 and 3). Open to any ACTIVE admin user; nothing is stored.
@RestController
@RequestMapping(AdminConstants.ADMIN_BASE_PATH + "/builder")
@RequiredArgsConstructor
public class TemplateBuilderController {

    private final TemplateBuilderService templateBuilderService;

    @PostMapping("/check-html")
    public ResponseEntity<ApiResponse<CheckHtmlResponseDTO>> checkHtml(@Valid @RequestBody CheckHtmlRequestDTO request) {
        return ResponseEntity.ok(ApiResponse.success("HTML checked",
                templateBuilderService.checkHtml(request.getTemplateHtml())));
    }

    @PostMapping("/mapping-preview")
    public ResponseEntity<ApiResponse<MappingPreviewResponseDTO>> mappingPreview(
            @Valid @RequestBody MappingPreviewRequestDTO request) {
        return ResponseEntity.ok(ApiResponse.success("Mapping preview", templateBuilderService.mappingPreview(request)));
    }
}
