package com.joshsoftware.templateDrivenDocumentService.service.admin.impl;

import com.joshsoftware.templateDrivenDocumentService.constants.AdminConstants;
import com.joshsoftware.templateDrivenDocumentService.dto.PageResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.OpenDraftDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.SourceVersionDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.TemplateDetailResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.TemplateSummaryResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.TemplateVersionResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.entity.ActiveTemplate;
import com.joshsoftware.templateDrivenDocumentService.entity.DraftTemplate;
import com.joshsoftware.templateDrivenDocumentService.enums.ActiveTemplateStatus;
import com.joshsoftware.templateDrivenDocumentService.exception.TemplateNotFoundException;
import com.joshsoftware.templateDrivenDocumentService.mapper.AdminDtoMapper;
import com.joshsoftware.templateDrivenDocumentService.repository.ActiveTemplateRepository;
import com.joshsoftware.templateDrivenDocumentService.repository.DraftTemplateRepository;
import com.joshsoftware.templateDrivenDocumentService.service.admin.TemplateQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

// Lists, details, version content and export of active templates.
@Service
@RequiredArgsConstructor
public class TemplateQueryServiceImpl implements TemplateQueryService {

    private static final String EXPORT_FILE_NAME = "%s-v%d.zip";

    private final ActiveTemplateRepository activeTemplateRepository;
    private final DraftTemplateRepository draftTemplateRepository;
    private final AdminDtoMapper mapper;
    private final JsonMapper jsonMapper;

    @Override
    public PageResponseDTO<TemplateSummaryResponseDTO> list(String query, ActiveTemplateStatus status, int page,
                                                            int size) {
        String pattern = "%" + (query == null ? "" : query.strip().toLowerCase(Locale.ROOT)) + "%";
        Set<ActiveTemplateStatus> statuses = status == null ? EnumSet.allOf(ActiveTemplateStatus.class)
                : EnumSet.of(status);
        Page<String> ids = activeTemplateRepository.findTemplateIds(pattern, statuses,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), AdminConstants.MAX_PAGE_SIZE)));

        Map<String, List<ActiveTemplate>> versions = activeTemplateRepository
                .findByTemplateIdInOrderByTemplateIdAscVersionDesc(ids.getContent()).stream()
                .collect(Collectors.groupingBy(ActiveTemplate::getTemplateId, LinkedHashMap::new, Collectors.toList()));
        Map<String, List<OpenDraftDTO>> drafts = openDrafts(ids.getContent());

        List<TemplateSummaryResponseDTO> content = ids.getContent().stream().map(id -> {
            List<ActiveTemplate> rows = versions.getOrDefault(id, List.of());
            ActiveTemplate latest = rows.getFirst();
            List<Integer> active = rows.stream().filter(t -> t.getStatus() == ActiveTemplateStatus.ACTIVE)
                    .map(ActiveTemplate::getVersion).sorted().toList();
            return new TemplateSummaryResponseDTO(id, latest.getDescription(), latest.getVersion(), active,
                    drafts.getOrDefault(id, List.of()));
        }).toList();
        return PageResponseDTO.of(ids, content);
    }

    @Override
    public TemplateDetailResponseDTO detail(String templateId) {
        List<ActiveTemplate> rows = activeTemplateRepository.findByTemplateIdOrderByVersionDesc(templateId);
        if (rows.isEmpty()) {
            throw new TemplateNotFoundException(templateId, null);
        }
        return new TemplateDetailResponseDTO(templateId, rows.getFirst().getDescription(),
                rows.stream().map(mapper::toVersionSummary).toList(), openDrafts(List.of(templateId)).getOrDefault(templateId, List.of()));
    }

    @Override
    public TemplateVersionResponseDTO version(String templateId, int version) {
        ActiveTemplate template = find(templateId, version);
        DraftTemplate draft = template.getDraftId() == null ? null
                : draftTemplateRepository.findById(template.getDraftId()).orElse(null);
        SourceVersionDTO source = draft == null || draft.getSourceTemplateVersionId() == null ? null
                : activeTemplateRepository.findById(draft.getSourceTemplateVersionId())
                .map(AdminDtoMapper::toSource).orElse(null);
        return TemplateVersionResponseDTO.builder()
                .templateVersionId(template.getId())
                .templateId(template.getTemplateId())
                .version(template.getVersion())
                .description(template.getDescription())
                .status(template.getStatus())
                .templateHtml(template.getTemplateHtml())
                .mapping(mapper.json(template.getMappingJson()))
                .contract(mapper.json(template.getContractJson()))
                .createdAt(template.getCreatedAt())
                .activatedAt(template.getActivatedAt())
                .activatedBy(template.getActivatedBy())
                .deactivatedAt(template.getDeactivatedAt())
                .deactivatedBy(template.getDeactivatedBy())
                .draftId(template.getDraftId())
                .sourceVersion(source)
                .builtBy(draft == null ? null : draft.getCreatedBy())
                .reviewedBy(draft == null ? null : draft.getReviewedBy())
                .reviewedAt(draft == null ? null : draft.getReviewedAt())
                .publishedBy(draft == null ? template.getCreatedBy() : draft.getPublishedBy())
                .publishedAt(draft == null ? template.getCreatedAt() : draft.getPublishedAt())
                .build();
    }

    @Override
    public TemplateExport export(String templateId, int version) {
        ActiveTemplate template = find(templateId, version);
        ObjectNode metadata = jsonMapper.createObjectNode()
                .put("templateId", template.getTemplateId())
                .put("version", template.getVersion())
                .put("description", template.getDescription())
                .put("status", template.getStatus().name());
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes, StandardCharsets.UTF_8)) {
            entry(zip, "template.html", template.getTemplateHtml());
            entry(zip, "mapping.json", template.getMappingJson());
            entry(zip, "contract.json", template.getContractJson());
            entry(zip, "template.json", jsonMapper.writerWithDefaultPrettyPrinter().writeValueAsString(metadata));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return new TemplateExport(EXPORT_FILE_NAME.formatted(template.getTemplateId(), template.getVersion()),
                bytes.toByteArray());
    }

    private ActiveTemplate find(String templateId, int version) {
        return activeTemplateRepository.findByTemplateIdAndVersion(templateId, version)
                .orElseThrow(() -> new TemplateNotFoundException(templateId, version));
    }

    private Map<String, List<OpenDraftDTO>> openDrafts(List<String> templateIds) {
        if (templateIds.isEmpty()) {
            return Map.of();
        }
        return draftTemplateRepository.findOpenByTemplateIdIn(templateIds).stream()
                .collect(Collectors.groupingBy(DraftTemplate::getTemplateId,
                        Collectors.mapping(d -> new OpenDraftDTO(d.getId(), d.getStage()), Collectors.toList())));
    }

    private static void entry(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
