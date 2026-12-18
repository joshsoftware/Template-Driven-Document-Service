package com.joshsoftware.templateDrivenDocumentService.service.admin.impl;

import com.joshsoftware.templateDrivenDocumentService.dto.CheckIssueDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.DraftResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.entity.DraftTemplate;
import com.joshsoftware.templateDrivenDocumentService.enums.DraftTemplateStage;
import com.joshsoftware.templateDrivenDocumentService.exception.DraftChangedException;
import com.joshsoftware.templateDrivenDocumentService.exception.InvalidRequestException;
import com.joshsoftware.templateDrivenDocumentService.exception.InvalidStateTransitionException;
import com.joshsoftware.templateDrivenDocumentService.exception.SelfReviewException;
import com.joshsoftware.templateDrivenDocumentService.exception.TemplateInvalidException;
import com.joshsoftware.templateDrivenDocumentService.mapper.AdminDtoMapper;
import com.joshsoftware.templateDrivenDocumentService.repository.DraftTemplateRepository;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminPrincipal;
import com.joshsoftware.templateDrivenDocumentService.service.admin.DraftReviewService;
import com.joshsoftware.templateDrivenDocumentService.service.admin.support.DraftLookup;
import com.joshsoftware.templateDrivenDocumentService.service.admin.support.DraftVerification;
import com.joshsoftware.templateDrivenDocumentService.service.admin.support.DraftVerifier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;

// Submit, approve, reject (Template Admin LLD v2 §4.4). Each step locks the draft row, so an edit, a second
// review or a publish racing with it waits and then finds the new stage. The checks always run again on the
// stored content: the stored statuses are for display only.
@Slf4j
@Service
@RequiredArgsConstructor
public class DraftReviewServiceImpl implements DraftReviewService {

    private final DraftTemplateRepository draftTemplateRepository;
    private final DraftVerifier verifier;
    private final DraftLookup lookup;
    private final AdminDtoMapper mapper;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    @Override
    public DraftResponseDTO submit(String draftId, int lockVersion, AdminPrincipal actor) {
        Result result = Objects.requireNonNull(transactionTemplate.execute(status -> {
            DraftTemplate draft = lookup.lock(draftId);
            if (!draft.getStage().isEditable()) {
                throw invalidStage("submit", draft);
            }
            if (draft.getLockVersion() != lockVersion) {
                throw new DraftChangedException(draft.getId());
            }
            DraftVerification verification = verifier.verify(draft);
            requireReady(draft, verification, "submit");
            verification.applyTo(draft);
            draft.moveTo(DraftTemplateStage.IN_REVIEW);
            draft.setSubmittedBy(actor.username());
            draft.setSubmittedAt(now());
            return new Result(draftTemplateRepository.saveAndFlush(draft), verification.issues());
        }));
        log.info("[DraftReviewServiceImpl#submit] draftId={} templateId={} by={}",
                result.draft().getId(), result.draft().getTemplateId(), actor.username());
        return toResponse(result.draft(), actor, result.issues());
    }

    @Override
    public DraftResponseDTO approve(String draftId, String comment, AdminPrincipal reviewer) {
        DraftTemplate approved = transactionTemplate.execute(status -> {
            DraftTemplate draft = lockForReview(draftId, "approve", reviewer);
            requireReady(draft, verifier.verify(draft), "approve");
            draft.moveTo(DraftTemplateStage.APPROVED);
            draft.setReviewComment(blankToNull(comment));
            draft.setReviewedBy(reviewer.username());
            draft.setReviewedAt(now());
            return draftTemplateRepository.saveAndFlush(draft);
        });
        DraftTemplate draft = Objects.requireNonNull(approved);
        log.info("[DraftReviewServiceImpl#approve] draftId={} templateId={} by={}",
                draft.getId(), draft.getTemplateId(), reviewer.username());
        return toResponse(draft, reviewer, null);
    }

    @Override
    public DraftResponseDTO reject(String draftId, String comment, AdminPrincipal reviewer) {
        DraftTemplate rejected = transactionTemplate.execute(status -> {
            DraftTemplate draft = lockForReview(draftId, "reject", reviewer);
            String reason = blankToNull(comment);
            if (reason == null) {
                throw new InvalidRequestException("reject needs a comment");
            }
            draft.moveTo(DraftTemplateStage.IN_PROGRESS);
            draft.setReviewComment(reason);
            draft.setReviewedBy(reviewer.username());
            draft.setReviewedAt(now());
            return draftTemplateRepository.saveAndFlush(draft);
        });
        DraftTemplate draft = Objects.requireNonNull(rejected);
        log.info("[DraftReviewServiceImpl#reject] draftId={} templateId={} by={}",
                draft.getId(), draft.getTemplateId(), reviewer.username());
        return toResponse(draft, reviewer, null);
    }

    // Lock, then stage IN_REVIEW, then maker-checker (LLD v2 §1.4)
    private DraftTemplate lockForReview(String draftId, String action, AdminPrincipal reviewer) {
        DraftTemplate draft = lookup.lock(draftId);
        if (draft.getStage() != DraftTemplateStage.IN_REVIEW) {
            throw invalidStage(action, draft);
        }
        if (DraftLookup.isSelfReview(draft, reviewer.username())) {
            throw new SelfReviewException(reviewer.username(), draft.getId());
        }
        return draft;
    }

    private static void requireReady(DraftTemplate draft, DraftVerification verification, String action) {
        List<CheckIssueDTO> blocking = DraftVerifier.blockingIssues(draft, verification);
        if (!blocking.isEmpty()) {
            throw new TemplateInvalidException("%s draftId=%s: %d blocking issue(s)"
                    .formatted(action, draft.getId(), blocking.size()), blocking);
        }
    }

    private static InvalidStateTransitionException invalidStage(String action, DraftTemplate draft) {
        return new InvalidStateTransitionException(
                "%s draftId=%s not allowed in stage %s".formatted(action, draft.getId(), draft.getStage()));
    }

    private DraftResponseDTO toResponse(DraftTemplate draft, AdminPrincipal caller, List<CheckIssueDTO> issues) {
        return mapper.toDraftResponse(draft, lookup.source(draft), lookup.expectedVersion(draft),
                DraftLookup.canReview(draft, caller), issues);
    }

    private OffsetDateTime now() {
        return OffsetDateTime.now(clock);
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }

    private record Result(DraftTemplate draft, List<CheckIssueDTO> issues) {
    }
}
