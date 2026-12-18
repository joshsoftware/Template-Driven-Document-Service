package com.joshsoftware.templateDrivenDocumentService.service.admin.impl;

import com.joshsoftware.templateDrivenDocumentService.constants.AdminConstants;
import com.joshsoftware.templateDrivenDocumentService.dto.PageResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.CopyFromRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.CreateDraftRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.SaveDraftRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.DraftResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.DraftSummaryResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.SourceVersionDTO;
import com.joshsoftware.templateDrivenDocumentService.entity.ActiveTemplate;
import com.joshsoftware.templateDrivenDocumentService.entity.AdminUser;
import com.joshsoftware.templateDrivenDocumentService.entity.DraftTemplate;
import com.joshsoftware.templateDrivenDocumentService.enums.DraftTemplateStage;
import com.joshsoftware.templateDrivenDocumentService.enums.DraftTemplateStatus;
import com.joshsoftware.templateDrivenDocumentService.exception.DraftChangedException;
import com.joshsoftware.templateDrivenDocumentService.exception.DraftExistsException;
import com.joshsoftware.templateDrivenDocumentService.exception.InvalidRequestException;
import com.joshsoftware.templateDrivenDocumentService.exception.InvalidStateTransitionException;
import com.joshsoftware.templateDrivenDocumentService.exception.InvalidUploadException;
import com.joshsoftware.templateDrivenDocumentService.exception.TemplateNotFoundException;
import com.joshsoftware.templateDrivenDocumentService.mapper.AdminDtoMapper;
import com.joshsoftware.templateDrivenDocumentService.repository.ActiveTemplateRepository;
import com.joshsoftware.templateDrivenDocumentService.repository.AdminUserRepository;
import com.joshsoftware.templateDrivenDocumentService.repository.DraftTemplateRepository;
import com.joshsoftware.templateDrivenDocumentService.repository.DraftTemplateSpecifications;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminPrincipal;
import com.joshsoftware.templateDrivenDocumentService.service.admin.DraftService;
import com.joshsoftware.templateDrivenDocumentService.service.admin.support.DraftContent;
import com.joshsoftware.templateDrivenDocumentService.service.admin.support.DraftContentReader;
import com.joshsoftware.templateDrivenDocumentService.service.admin.support.DraftLookup;
import com.joshsoftware.templateDrivenDocumentService.service.admin.support.DraftVerification;
import com.joshsoftware.templateDrivenDocumentService.service.admin.support.DraftVerifier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

// Create, copy, save, discard and read drafts (Template Admin LLD v2 §4.3, §4.6).
// The checks run outside the transaction; the transaction only locks, compares and writes.
@Slf4j
@Service
@RequiredArgsConstructor
public class DraftServiceImpl implements DraftService {

    private static final String ONE_OPEN_DRAFT = "uq_draft_templates_one_open";

    private final DraftTemplateRepository draftTemplateRepository;
    private final ActiveTemplateRepository activeTemplateRepository;
    private final AdminUserRepository adminUserRepository;
    private final DraftContentReader contentReader;
    private final DraftVerifier verifier;
    private final DraftLookup lookup;
    private final AdminDtoMapper mapper;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    @Override
    public DraftResponseDTO create(CreateDraftRequestDTO request, AdminPrincipal actor) {
        boolean copy = request.getCopyFrom() != null;
        if (copy && request.hasContent()) {
            throw new InvalidUploadException("content and copyFrom both sent");
        }
        if (!copy && request.getTemplateId() == null) {
            throw new InvalidRequestException("templateId or copyFrom is required");
        }

        DraftTemplate draft = new DraftTemplate();
        ActiveTemplate source = null;
        if (copy) {
            source = copySource(request.getCopyFrom());
            draft.setTemplateId(source.getTemplateId());
            draft.setSourceTemplateVersionId(source.getId());
            setContent(draft, new DraftContent(source.getDescription(), source.getTemplateHtml(),
                    source.getMappingJson(), source.getContractJson()));
        } else {
            draft.setTemplateId(request.getTemplateId());
            setContent(draft, contentReader.read(request.getDescription(), request.getTemplateHtml(),
                    request.getMapping(), request.getContract()));
        }
        DraftVerification verification = verifier.verify(draft);
        verification.applyTo(draft);
        OffsetDateTime now = now();
        draft.setCreatedBy(actor.username());
        draft.setCreatedAt(now);
        draft.setUpdatedBy(actor.username());
        draft.setUpdatedAt(now);

        DraftTemplate saved = insert(draft);
        log.info("[DraftServiceImpl#create] draftId={} templateId={} copyOf={} by={}",
                saved.getId(), saved.getTemplateId(), source == null ? null : source.getVersion(), actor.username());
        return mapper.toDraftResponse(saved, AdminDtoMapper.toSource(source), lookup.expectedVersion(saved), null,
                verification.issues());
    }

    @Override
    public DraftResponseDTO get(String draftId, AdminPrincipal caller) {
        DraftTemplate draft = lookup.find(draftId);
        return mapper.toDraftResponse(draft, lookup.source(draft), lookup.expectedVersion(draft),
                DraftLookup.canReview(draft, caller), null);
    }

    @Override
    public PageResponseDTO<DraftSummaryResponseDTO> list(DraftTemplateStage stage, DraftTemplateStatus status,
                                                         String templateId, String createdBy, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0),
                Math.min(Math.max(size, 1), AdminConstants.MAX_PAGE_SIZE), Sort.by(Sort.Direction.DESC, "updatedAt"));
        Page<DraftTemplate> drafts = draftTemplateRepository.findAll(
                DraftTemplateSpecifications.filter(stage, status, templateId, createdBy), pageable);

        Map<String, String> names = adminUserRepository.findByUsernameIn(
                        drafts.stream().map(DraftTemplate::getCreatedBy).collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(AdminUser::getUsername, AdminUser::getDisplayName));
        Map<UUID, SourceVersionDTO> sources = activeTemplateRepository.findAllById(
                        drafts.stream().map(DraftTemplate::getSourceTemplateVersionId).filter(Objects::nonNull)
                                .collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(ActiveTemplate::getId, AdminDtoMapper::toSource));
        return PageResponseDTO.of(drafts, (Function<DraftTemplate, DraftSummaryResponseDTO>) d -> mapper.toDraftSummary(
                d, d.getSourceTemplateVersionId() == null ? null : sources.get(d.getSourceTemplateVersionId()),
                names.get(d.getCreatedBy())));
    }

    @Override
    public DraftResponseDTO save(String draftId, SaveDraftRequestDTO request, AdminPrincipal actor) {
        UUID id = lookup.parseId(draftId);
        DraftContent content = contentReader.read(request.getDescription(), request.getTemplateHtml(),
                request.getMapping(), request.getContract());
        DraftVerification verification = verifier.verify(content.templateHtml(), content.mappingJson(),
                content.contractJson());

        DraftTemplate saved = transactionTemplate.execute(status -> {
            DraftTemplate draft = lookup.lock(id.toString());
            requireEditable(draft, "save");
            if (!Objects.equals(draft.getLockVersion(), request.getLockVersion())) {
                throw new DraftChangedException(draft.getId());
            }
            setContent(draft, content);
            verification.applyTo(draft);
            draft.setUpdatedBy(actor.username());
            draft.setUpdatedAt(now());
            return draftTemplateRepository.saveAndFlush(draft);
        });
        DraftTemplate draft = Objects.requireNonNull(saved);
        log.info("[DraftServiceImpl#save] draftId={} stage={} verification={}/{}/{} by={}", draft.getId(),
                draft.getStage(), verification.templateHtml(), verification.mapping(), verification.contract(),
                actor.username());
        return mapper.toDraftResponse(draft, lookup.source(draft), lookup.expectedVersion(draft), null,
                verification.issues());
    }

    @Override
    public void discard(String draftId, AdminPrincipal actor) {
        UUID id = lookup.parseId(draftId);
        transactionTemplate.executeWithoutResult(status -> {
            DraftTemplate draft = lookup.lock(id.toString());
            requireEditable(draft, "discard");
            draftTemplateRepository.delete(draft);
            draftTemplateRepository.flush();
        });
        log.info("[DraftServiceImpl#discard] draftId={} by={}", id, actor.username());
    }

    private ActiveTemplate copySource(CopyFromRequestDTO copyFrom) {
        return activeTemplateRepository.findByTemplateIdAndVersion(copyFrom.getTemplateId(), copyFrom.getVersion())
                .orElseThrow(() -> new TemplateNotFoundException(copyFrom.getTemplateId(), copyFrom.getVersion()));
    }

    // One open draft per templateId: checked first for a clear answer, and backed by uq_draft_templates_one_open
    // when two creates race
    private DraftTemplate insert(DraftTemplate draft) {
        try {
            return Objects.requireNonNull(transactionTemplate.execute(status -> {
                draftTemplateRepository.findOpenByTemplateId(draft.getTemplateId()).ifPresent(open -> {
                    throw new DraftExistsException(draft.getTemplateId(), open.getId());
                });
                return draftTemplateRepository.saveAndFlush(draft);
            }));
        } catch (DataIntegrityViolationException e) {
            if (mentions(e, ONE_OPEN_DRAFT)) {
                UUID openId = draftTemplateRepository.findOpenByTemplateId(draft.getTemplateId())
                        .map(DraftTemplate::getId).orElse(null);
                throw new DraftExistsException(draft.getTemplateId(), openId);
            }
            throw e;
        }
    }

    private static void requireEditable(DraftTemplate draft, String action) {
        if (!draft.getStage().isEditable()) {
            throw new InvalidStateTransitionException(
                    "%s draftId=%s not allowed in stage %s".formatted(action, draft.getId(), draft.getStage()));
        }
    }

    private static void setContent(DraftTemplate draft, DraftContent content) {
        draft.setDescription(content.description());
        draft.setTemplateHtml(content.templateHtml());
        draft.setMappingJson(content.mappingJson());
        draft.setContractJson(content.contractJson());
    }

    private OffsetDateTime now() {
        return OffsetDateTime.now(clock);
    }

    private static boolean mentions(Throwable e, String constraint) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t.getMessage() != null && t.getMessage().contains(constraint)) {
                return true;
            }
        }
        return false;
    }
}
