package com.joshsoftware.templateDrivenDocumentService.controller.admin;

import com.joshsoftware.templateDrivenDocumentService.constants.AdminConstants;
import com.joshsoftware.templateDrivenDocumentService.dto.ApiResponse;
import com.joshsoftware.templateDrivenDocumentService.dto.PageResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.CreateDraftRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.SaveDraftRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.DraftResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.DraftSummaryResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.enums.AdminRole;
import com.joshsoftware.templateDrivenDocumentService.enums.DraftTemplateStage;
import com.joshsoftware.templateDrivenDocumentService.enums.DraftTemplateStatus;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminPrincipal;
import com.joshsoftware.templateDrivenDocumentService.security.admin.RequiresRole;
import com.joshsoftware.templateDrivenDocumentService.service.admin.DraftService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Drafts: create, copy, save, discard and read (Template Admin LLD v2 §4.3, §5).
// MAKER builds; any ACTIVE admin user reads. draftId is a String so a malformed id
// is our 404 DRAFT_NOT_FOUND, not Spring's 400. Template content is never logged.
@Slf4j
@RestController
@RequestMapping(AdminConstants.ADMIN_BASE_PATH + "/drafts")
@RequiredArgsConstructor
public class DraftController {

    private final DraftService draftService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponseDTO<DraftSummaryResponseDTO>>> listDrafts(
            @RequestParam(required = false) DraftTemplateStage stage,
            @RequestParam(required = false) DraftTemplateStatus status,
            @RequestParam(required = false) String templateId,
            @RequestParam(required = false) String createdBy,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Drafts",
                draftService.list(stage, status, templateId, createdBy, page, size)));
    }

    @PostMapping
    @RequiresRole(AdminRole.MAKER)
    public ResponseEntity<ApiResponse<DraftResponseDTO>> createDraft(@Valid @RequestBody CreateDraftRequestDTO request,
                                                                     AdminPrincipal principal) {
        log.info("[DraftController#createDraft] start templateId={} copy={}", request.getTemplateId(),
                request.getCopyFrom() != null);
        DraftResponseDTO draft = draftService.create(request, principal);
        log.info("[DraftController#createDraft] end draftId={}", draft.draftId());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created("Draft created", draft));
    }

    @GetMapping("/{draftId}")
    public ResponseEntity<ApiResponse<DraftResponseDTO>> getDraft(@PathVariable String draftId,
                                                                  AdminPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success("Draft", draftService.get(draftId, principal)));
    }

    @PutMapping("/{draftId}")
    @RequiresRole(AdminRole.MAKER)
    public ResponseEntity<ApiResponse<DraftResponseDTO>> saveDraft(@PathVariable String draftId,
                                                                   @Valid @RequestBody SaveDraftRequestDTO request,
                                                                   AdminPrincipal principal) {
        log.info("[DraftController#saveDraft] start draftId={}", draftId);
        DraftResponseDTO draft = draftService.save(draftId, request, principal);
        log.info("[DraftController#saveDraft] end draftId={} lockVersion={}", draftId, draft.lockVersion());
        return ResponseEntity.ok(ApiResponse.success("Draft saved", draft));
    }

    @DeleteMapping("/{draftId}")
    @RequiresRole(AdminRole.MAKER)
    public ResponseEntity<ApiResponse<Void>> discardDraft(@PathVariable String draftId, AdminPrincipal principal) {
        log.info("[DraftController#discardDraft] start draftId={}", draftId);
        draftService.discard(draftId, principal);
        log.info("[DraftController#discardDraft] end draftId={}", draftId);
        return ResponseEntity.ok(ApiResponse.success("Draft discarded", null));
    }
}
