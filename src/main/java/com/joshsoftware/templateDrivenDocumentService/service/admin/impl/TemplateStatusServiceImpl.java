package com.joshsoftware.templateDrivenDocumentService.service.admin.impl;

import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.TemplateVersionSummaryDTO;
import com.joshsoftware.templateDrivenDocumentService.entity.ActiveTemplate;
import com.joshsoftware.templateDrivenDocumentService.enums.ActiveTemplateStatus;
import com.joshsoftware.templateDrivenDocumentService.exception.InvalidStateTransitionException;
import com.joshsoftware.templateDrivenDocumentService.exception.TemplateNotFoundException;
import com.joshsoftware.templateDrivenDocumentService.mapper.AdminDtoMapper;
import com.joshsoftware.templateDrivenDocumentService.repository.ActiveTemplateRepository;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminPrincipal;
import com.joshsoftware.templateDrivenDocumentService.service.admin.TemplateStatusService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;

// Activate / deactivate (Template Admin LLD v2 §4.5). Takes the templateId's advisory lock first, the same one
// publish takes, so these and publish run one after the other. No checks: the content was verified and reviewed before publishing and can't change.
@Slf4j
@Service
@RequiredArgsConstructor
public class TemplateStatusServiceImpl implements TemplateStatusService {

    private final ActiveTemplateRepository activeTemplateRepository;
    private final AdminDtoMapper mapper;
    private final Clock clock;

    @Override
    @Transactional
    public TemplateVersionSummaryDTO activate(String templateId, int version, AdminPrincipal actor) {
        ActiveTemplate template = lockVersion(templateId, version);
        if (template.getStatus() == ActiveTemplateStatus.ACTIVE) {
            return mapper.toVersionSummary(template);
        }
        template.setStatus(ActiveTemplateStatus.ACTIVE);
        template.setActivatedAt(OffsetDateTime.now(clock));
        template.setActivatedBy(actor.username());
        ActiveTemplate saved = activeTemplateRepository.saveAndFlush(template);
        log.info("[TemplateStatusServiceImpl#activate] templateId={} version={} by={}",
                templateId, version, actor.username());
        return mapper.toVersionSummary(saved);
    }

    @Override
    @Transactional
    public TemplateVersionSummaryDTO deactivate(String templateId, int version, AdminPrincipal actor) {
        ActiveTemplate template = lockVersion(templateId, version);
        if (template.getStatus() == ActiveTemplateStatus.INACTIVE) {
            throw new InvalidStateTransitionException(
                    "templateId=%s version=%d is already INACTIVE".formatted(templateId, version));
        }
        template.setStatus(ActiveTemplateStatus.INACTIVE);
        template.setDeactivatedAt(OffsetDateTime.now(clock));
        template.setDeactivatedBy(actor.username());
        ActiveTemplate saved = activeTemplateRepository.saveAndFlush(template);
        log.info("[TemplateStatusServiceImpl#deactivate] templateId={} version={} by={}",
                templateId, version, actor.username());
        return mapper.toVersionSummary(saved);
    }

    // Read after the lock is held, so the status checked is the one the last committed change left
    private ActiveTemplate lockVersion(String templateId, int version) {
        activeTemplateRepository.lockTemplateId(templateId);
        return activeTemplateRepository.findByTemplateIdAndVersion(templateId, version)
                .orElseThrow(() -> new TemplateNotFoundException(templateId, version));
    }
}
