package com.joshsoftware.templateDrivenDocumentService.service.impl;

import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.DocumentDefinition;
import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.DocumentDefinitionParser;
import com.joshsoftware.templateDrivenDocumentService.engine.generator.definition.DocumentDefinitionRegistry;
import com.joshsoftware.templateDrivenDocumentService.entity.ActiveTemplate;
import com.joshsoftware.templateDrivenDocumentService.enums.ActiveTemplateStatus;
import com.joshsoftware.templateDrivenDocumentService.exception.ConfigNotFoundException;
import com.joshsoftware.templateDrivenDocumentService.repository.ActiveTemplateRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// DB-backed registry: loads the requested active_templates row and parses it into a DocumentDefinition.
// Only published, reviewed content is in active_templates, so drafts can never be served here.
// Stage 1 has no config cache, so every request reads and parses the row again.
// Lives outside engine because it uses JPA; EngineConfig creates the bean.
@Slf4j
@RequiredArgsConstructor
public class DbDocumentDefinitionRegistry implements DocumentDefinitionRegistry {

    private final ActiveTemplateRepository activeTemplateRepository;
    private final DocumentDefinitionParser parser;

    // ConfigNotFoundException (404) when the version doesn't exist or is INACTIVE,
    // InvalidDefinitionException (500) when its stored config is broken
    @Override
    public DocumentDefinition get(String templateId, int version) {
        ActiveTemplate template = activeTemplateRepository.findByTemplateIdAndVersion(templateId, version)
                .filter(t -> t.getStatus() == ActiveTemplateStatus.ACTIVE)
                .orElseThrow(() -> new ConfigNotFoundException(templateId, version));
        DocumentDefinition definition = parser.parse(template.getId(), template.getTemplateId(),
                template.getVersion(), template.getTemplateHtml(), template.getContractJson(),
                template.getMappingJson());
        log.debug("[DbDocumentDefinitionRegistry#get] loaded templateId={} version={} templateVersionId={}",
                templateId, definition.version(), definition.templateVersionId());
        return definition;
    }
}
