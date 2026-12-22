package com.joshsoftware.templateDrivenDocumentService.service.admin.impl;

import com.joshsoftware.templateDrivenDocumentService.dto.ViolationDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.DryRunResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.DocumentDefinition;
import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.DocumentDefinitionParser;
import com.joshsoftware.templateDrivenDocumentService.engine.common.exception.EngineException;
import com.joshsoftware.templateDrivenDocumentService.engine.generator.contract.ContractValidator;
import com.joshsoftware.templateDrivenDocumentService.engine.generator.contract.DataContractViolationException;
import com.joshsoftware.templateDrivenDocumentService.engine.generator.mapping.MappingEngine;
import com.joshsoftware.templateDrivenDocumentService.engine.generator.render.PdfRenderer;
import com.joshsoftware.templateDrivenDocumentService.engine.generator.render.TemplateRenderer;
import com.joshsoftware.templateDrivenDocumentService.entity.ActiveTemplate;
import com.joshsoftware.templateDrivenDocumentService.entity.DraftTemplate;
import com.joshsoftware.templateDrivenDocumentService.exception.PreviewFailedException;
import com.joshsoftware.templateDrivenDocumentService.exception.TemplateNotFoundException;
import com.joshsoftware.templateDrivenDocumentService.repository.ActiveTemplateRepository;
import com.joshsoftware.templateDrivenDocumentService.service.admin.TemplatePreviewService;
import com.joshsoftware.templateDrivenDocumentService.service.admin.support.DraftLookup;
import com.joshsoftware.templateDrivenDocumentService.service.admin.support.DraftVerification;
import com.joshsoftware.templateDrivenDocumentService.service.admin.support.DraftVerifier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

// Runs the generate path's engine steps on a draft or a version without storing anything.
// The draft's parts are checked again on its stored content. Preview needs all three to PASS, so unsafe HTML is
// never rendered; dry-run never renders, so it needs only mapping and contract.
// A payload that breaks the contract is 422 DATA_CONTRACT_VIOLATION with the fields (preview) or listed (dry-run);
// any other engine failure is 422 PREVIEW_FAILED.
@Slf4j
@Service
@RequiredArgsConstructor
public class TemplatePreviewServiceImpl implements TemplatePreviewService {

    private final DraftLookup lookup;
    private final DraftVerifier verifier;
    private final ActiveTemplateRepository activeTemplateRepository;
    private final DocumentDefinitionParser parser;
    private final MappingEngine mappingEngine;
    private final ContractValidator contractValidator;
    private final TemplateRenderer templateRenderer;
    private final PdfRenderer pdfRenderer;

    @Override
    public byte[] previewDraft(String draftId, JsonNode payload) {
        return render(draftDefinition(draftId, true), payload);
    }

    @Override
    public DryRunResponseDTO dryRunDraft(String draftId, JsonNode payload) {
        return dryRun(draftDefinition(draftId, false), payload);
    }

    @Override
    public byte[] previewVersion(String templateId, int version, JsonNode payload) {
        return render(versionDefinition(templateId, version), payload);
    }

    @Override
    public DryRunResponseDTO dryRunVersion(String templateId, int version, JsonNode payload) {
        return dryRun(versionDefinition(templateId, version), payload);
    }

    private DocumentDefinition draftDefinition(String draftId, boolean rendersHtml) {
        DraftTemplate draft = lookup.find(draftId);
        DraftVerification verification = verifier.verify(draft);
        if (rendersHtml ? !verification.allPass() : !verification.dataPartsPass()) {
            throw new PreviewFailedException("draftId=%s has a part that fails verification".formatted(draft.getId()));
        }
        // Preview only: the id and version are never stored
        Integer expected = lookup.expectedVersion(draft);
        int version = expected == null ? 1 : expected;
        // A dry-run never reads the HTML, which may be missing; the definition only needs it non-null
        String html = rendersHtml || draft.getTemplateHtml() != null ? draft.getTemplateHtml() : "";
        return load(() -> parser.parse(draft.getId(), draft.getTemplateId(), version, html,
                draft.getContractJson(), draft.getMappingJson()));
    }

    private DocumentDefinition versionDefinition(String templateId, int version) {
        ActiveTemplate template = activeTemplateRepository.findByTemplateIdAndVersion(templateId, version)
                .orElseThrow(() -> new TemplateNotFoundException(templateId, version));
        return load(() -> parser.parse(template.getId(), template.getTemplateId(), template.getVersion(),
                template.getTemplateHtml(), template.getContractJson(), template.getMappingJson()));
    }

    private byte[] render(DocumentDefinition definition, JsonNode payload) {
        long start = System.currentTimeMillis();
        try {
            JsonNode mapped = mappingEngine.transform(definition, payload);
            Map<String, Object> model = contractValidator.validate(definition, mapped);
            String xhtml = templateRenderer.renderXhtml(definition, model);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            pdfRenderer.render(xhtml, out);
            log.info("[TemplatePreviewServiceImpl#render] templateId={} bytes={} durationMs={}",
                    definition.templateId(), out.size(), System.currentTimeMillis() - start);
            return out.toByteArray();
        } catch (DataContractViolationException e) {
            throw e;
        } catch (EngineException e) {
            throw new PreviewFailedException("preview templateId=%s failed: %s"
                    .formatted(definition.templateId(), e.getClass().getSimpleName()), e);
        }
    }

    private DryRunResponseDTO dryRun(DocumentDefinition definition, JsonNode payload) {
        JsonNode mapped;
        try {
            mapped = mappingEngine.transform(definition, payload);
        } catch (EngineException e) {
            throw new PreviewFailedException("dry-run templateId=%s mapping failed: %s"
                    .formatted(definition.templateId(), e.getClass().getSimpleName()), e);
        }
        List<ViolationDTO> violations;
        try {
            contractValidator.validate(definition, mapped);
            violations = List.of();
        } catch (DataContractViolationException e) {
            violations = e.getViolations().stream().map(v -> new ViolationDTO(v.getField(), v.getRule())).toList();
        }
        return new DryRunResponseDTO(mapped, violations);
    }

    private static DocumentDefinition load(Supplier<DocumentDefinition> parse) {
        try {
            return parse.get();
        } catch (EngineException e) {
            throw new PreviewFailedException("definition does not load: " + e.getClass().getSimpleName(), e);
        }
    }
}
