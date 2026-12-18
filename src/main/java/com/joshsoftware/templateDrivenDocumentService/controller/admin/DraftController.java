package com.joshsoftware.templateDrivenDocumentService.controller.admin;

import com.joshsoftware.templateDrivenDocumentService.constants.AdminConstants;
import com.joshsoftware.templateDrivenDocumentService.dto.ApiResponse;
import com.joshsoftware.templateDrivenDocumentService.dto.PageResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.CreateDraftRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.LockVersionRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.PreviewRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.ReviewDraftRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.SaveDraftRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.DraftResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.DraftSummaryResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.DryRunResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.PublishResultResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.enums.AdminRole;
import com.joshsoftware.templateDrivenDocumentService.enums.DraftTemplateStage;
import com.joshsoftware.templateDrivenDocumentService.enums.DraftTemplateStatus;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminPrincipal;
import com.joshsoftware.templateDrivenDocumentService.security.admin.RequiresRole;
import com.joshsoftware.templateDrivenDocumentService.service.admin.DraftPublishService;
import com.joshsoftware.templateDrivenDocumentService.service.admin.DraftReviewService;
import com.joshsoftware.templateDrivenDocumentService.service.admin.DraftService;
import com.joshsoftware.templateDrivenDocumentService.service.admin.TemplatePreviewService;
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

// Drafts: build, review and publish (Template Admin LLD v2 §4, §5).
// MAKER builds and submits; CHECKER approves, rejects and publishes. draftId is a String so a malformed id
// is our 404 DRAFT_NOT_FOUND, not Spring's 400. Payloads and template content are never logged.
@Slf4j
@RestController
@RequestMapping(AdminConstants.ADMIN_BASE_PATH + "/drafts")
@RequiredArgsConstructor
public class DraftController {

    private final DraftService draftService;
    private final DraftReviewService draftReviewService;
    private final DraftPublishService draftPublishService;
    private final TemplatePreviewService templatePreviewService;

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

    @PostMapping("/{draftId}/preview")
    @RequiresRole({AdminRole.MAKER, AdminRole.CHECKER})
    public ResponseEntity<byte[]> previewDraft(@PathVariable String draftId,
                                               @Valid @RequestBody PreviewRequestDTO request) {
        log.info("[DraftController#previewDraft] start draftId={}", draftId);
        byte[] pdf = templatePreviewService.previewDraft(draftId, request.getPayload());
        log.info("[DraftController#previewDraft] end draftId={} bytes={}", draftId, pdf.length);
        return AdminResponses.pdf(pdf, "draft-preview.pdf");
    }

    @PostMapping("/{draftId}/dry-run")
    @RequiresRole({AdminRole.MAKER, AdminRole.CHECKER})
    public ResponseEntity<ApiResponse<DryRunResponseDTO>> dryRunDraft(@PathVariable String draftId,
                                                                      @Valid @RequestBody PreviewRequestDTO request) {
        return ResponseEntity.ok(ApiResponse.success("Dry run",
                templatePreviewService.dryRunDraft(draftId, request.getPayload())));
    }

    @PostMapping("/{draftId}/submit")
    @RequiresRole(AdminRole.MAKER)
    public ResponseEntity<ApiResponse<DraftResponseDTO>> submitDraft(@PathVariable String draftId,
                                                                     @Valid @RequestBody LockVersionRequestDTO request,
                                                                     AdminPrincipal principal) {
        log.info("[DraftController#submitDraft] start draftId={}", draftId);
        DraftResponseDTO draft = draftReviewService.submit(draftId, request.getLockVersion(), principal);
        log.info("[DraftController#submitDraft] end draftId={} stage={}", draftId, draft.stage());
        return ResponseEntity.ok(ApiResponse.success("Draft submitted for review", draft));
    }

    @PostMapping("/{draftId}/approve")
    @RequiresRole(AdminRole.CHECKER)
    public ResponseEntity<ApiResponse<DraftResponseDTO>> approveDraft(@PathVariable String draftId,
                                                                      @Valid @RequestBody(required = false)
                                                                      ReviewDraftRequestDTO request,
                                                                      AdminPrincipal principal) {
        log.info("[DraftController#approveDraft] start draftId={}", draftId);
        DraftResponseDTO draft = draftReviewService.approve(draftId, request == null ? null : request.getComment(),
                principal);
        log.info("[DraftController#approveDraft] end draftId={} stage={}", draftId, draft.stage());
        return ResponseEntity.ok(ApiResponse.success("Draft approved", draft));
    }

    @PostMapping("/{draftId}/reject")
    @RequiresRole(AdminRole.CHECKER)
    public ResponseEntity<ApiResponse<DraftResponseDTO>> rejectDraft(@PathVariable String draftId,
                                                                     @Valid @RequestBody ReviewDraftRequestDTO request,
                                                                     AdminPrincipal principal) {
        log.info("[DraftController#rejectDraft] start draftId={}", draftId);
        DraftResponseDTO draft = draftReviewService.reject(draftId, request.getComment(), principal);
        log.info("[DraftController#rejectDraft] end draftId={} stage={}", draftId, draft.stage());
        return ResponseEntity.ok(ApiResponse.success("Draft rejected", draft));
    }

    @PostMapping("/{draftId}/publish")
    @RequiresRole(AdminRole.CHECKER)
    public ResponseEntity<ApiResponse<PublishResultResponseDTO>> publishDraft(@PathVariable String draftId,
                                                                              AdminPrincipal principal) {
        log.info("[DraftController#publishDraft] start draftId={}", draftId);
        PublishResultResponseDTO result = draftPublishService.publish(draftId, principal);
        log.info("[DraftController#publishDraft] end draftId={} templateId={} version={}",
                draftId, result.templateId(), result.version());
        return ResponseEntity.ok(ApiResponse.success("Draft published", result));
    }
}
