package com.joshsoftware.templateDrivenDocumentService.service.admin.impl;

import com.joshsoftware.templateDrivenDocumentService.dto.CheckIssueDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.PublishResultResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.DocumentDefinitionParser;
import com.joshsoftware.templateDrivenDocumentService.engine.common.exception.InvalidDefinitionException;
import com.joshsoftware.templateDrivenDocumentService.entity.ActiveTemplate;
import com.joshsoftware.templateDrivenDocumentService.entity.DraftTemplate;
import com.joshsoftware.templateDrivenDocumentService.enums.ActiveTemplateStatus;
import com.joshsoftware.templateDrivenDocumentService.enums.DraftTemplateStage;
import com.joshsoftware.templateDrivenDocumentService.exception.InvalidStateTransitionException;
import com.joshsoftware.templateDrivenDocumentService.exception.TemplateInvalidException;
import com.joshsoftware.templateDrivenDocumentService.repository.ActiveTemplateRepository;
import com.joshsoftware.templateDrivenDocumentService.repository.DraftTemplateRepository;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminPrincipal;
import com.joshsoftware.templateDrivenDocumentService.service.admin.DraftPublishService;
import com.joshsoftware.templateDrivenDocumentService.service.admin.support.DraftLookup;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;

// Publish (Template Admin LLD v2 §4.4): lock the draft, then its templateId, take the next
// version number, insert the ACTIVE version and move the draft to PUBLISHED, all in one transaction.
// Other ACTIVE versions are left alone: callers move to the new one by sending its version.
@Slf4j
@Service
@RequiredArgsConstructor
public class DraftPublishServiceImpl implements DraftPublishService {

    private final DraftTemplateRepository draftTemplateRepository;
    private final ActiveTemplateRepository activeTemplateRepository;
    private final DocumentDefinitionParser parser;
    private final DraftLookup lookup;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    @Override
    public PublishResultResponseDTO publish(String draftId, AdminPrincipal publisher) {
        PublishResultResponseDTO result = Objects.requireNonNull(transactionTemplate.execute(status -> {
            DraftTemplate draft = lookup.lock(draftId);
            if (draft.getStage() != DraftTemplateStage.APPROVED) {
                throw new InvalidStateTransitionException("publish draftId=%s not allowed in stage %s"
                        .formatted(draft.getId(), draft.getStage()));
            }
            int version = nextVersion(draft.getTemplateId());
            parseGuard(draft, version);

            OffsetDateTime now = OffsetDateTime.now(clock);
            ActiveTemplate active = new ActiveTemplate();
            active.setTemplateId(draft.getTemplateId());
            active.setVersion(version);
            active.setDescription(draft.getDescription());
            active.setStatus(ActiveTemplateStatus.ACTIVE);
            active.setTemplateHtml(draft.getTemplateHtml());
            active.setMappingJson(draft.getMappingJson());
            active.setContractJson(draft.getContractJson());
            active.setCreatedBy(publisher.username());
            active.setCreatedAt(now);
            active.setActivatedAt(now);
            active.setActivatedBy(publisher.username());
            active.setDraftId(draft.getId());
            ActiveTemplate saved = activeTemplateRepository.saveAndFlush(active);

            draft.moveTo(DraftTemplateStage.PUBLISHED);
            draft.setPublishedBy(publisher.username());
            draft.setPublishedAt(now);
            draftTemplateRepository.saveAndFlush(draft);
            return new PublishResultResponseDTO(draft.getId(), draft.getStage(), draft.getStatus(),
                    saved.getTemplateId(), saved.getVersion(), saved.getId());
        }));
        log.info("[DraftPublishServiceImpl#publish] draftId={} templateId={} version={} templateVersionId={} by={}",
                result.draftId(), result.templateId(), result.version(), result.templateVersionId(),
                publisher.username());
        return result;
    }

    // Takes the templateId's advisory lock before reading the highest version, so two publishes, the first one
    // included, can't take one number; uq_active_templates_template_id_version is the backstop
    private int nextVersion(String templateId) {
        activeTemplateRepository.lockTemplateId(templateId);
        return activeTemplateRepository.findHighestVersion(templateId) + 1;
    }

    // Last guard: the same load the generate path runs. Content can't have changed since approval.
    private void parseGuard(DraftTemplate draft, int version) {
        try {
            parser.parse(draft.getId(), draft.getTemplateId(), version, draft.getTemplateHtml(),
                    draft.getContractJson(), draft.getMappingJson());
        } catch (InvalidDefinitionException e) {
            throw new TemplateInvalidException("publish draftId=%s: definition does not load".formatted(draft.getId()),
                    List.of(new CheckIssueDTO("ERROR", "CONTRACT", "definition", "DEFINITION_INVALID",
                            e.getMessage())));
        }
    }
}
