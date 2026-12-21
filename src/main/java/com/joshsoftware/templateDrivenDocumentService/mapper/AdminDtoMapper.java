package com.joshsoftware.templateDrivenDocumentService.mapper;

import com.joshsoftware.templateDrivenDocumentService.dto.CheckIssueDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.AdminUserResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.DraftResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.DraftSummaryResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.SourceVersionDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.TemplateVersionSummaryDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.VerificationDTO;
import com.joshsoftware.templateDrivenDocumentService.entity.ActiveTemplate;
import com.joshsoftware.templateDrivenDocumentService.entity.AdminUser;
import com.joshsoftware.templateDrivenDocumentService.entity.DraftTemplate;
import com.joshsoftware.templateDrivenDocumentService.enums.AdminRole;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

// Entity -> response DTO for the template admin API. Never returns entities.
@Component
@RequiredArgsConstructor
public class AdminDtoMapper {

    private final JsonMapper jsonMapper;

    public DraftResponseDTO toDraftResponse(DraftTemplate draft, SourceVersionDTO source, Integer expectedVersion,
                                            Boolean canReview, List<CheckIssueDTO> issues) {
        return DraftResponseDTO.builder()
                .draftId(draft.getId())
                .templateId(draft.getTemplateId())
                .description(draft.getDescription())
                .templateHtml(draft.getTemplateHtml())
                .mapping(json(draft.getMappingJson()))
                .contract(json(draft.getContractJson()))
                .stage(draft.getStage())
                .status(draft.getStatus())
                .lockVersion(draft.getLockVersion())
                .verification(verification(draft))
                .sourceVersion(source)
                .expectedVersion(expectedVersion)
                .reviewComment(draft.getReviewComment())
                .createdBy(draft.getCreatedBy())
                .createdAt(draft.getCreatedAt())
                .updatedBy(draft.getUpdatedBy())
                .updatedAt(draft.getUpdatedAt())
                .submittedBy(draft.getSubmittedBy())
                .submittedAt(draft.getSubmittedAt())
                .reviewedBy(draft.getReviewedBy())
                .reviewedAt(draft.getReviewedAt())
                .publishedBy(draft.getPublishedBy())
                .publishedAt(draft.getPublishedAt())
                .canReview(canReview)
                .issues(issues == null ? null : List.copyOf(issues))
                .build();
    }

    public DraftSummaryResponseDTO toDraftSummary(DraftTemplate draft, SourceVersionDTO source, String createdByName) {
        return DraftSummaryResponseDTO.builder()
                .draftId(draft.getId())
                .templateId(draft.getTemplateId())
                .description(draft.getDescription())
                .stage(draft.getStage())
                .status(draft.getStatus())
                .verification(verification(draft))
                .sourceVersion(source)
                .createdBy(draft.getCreatedBy())
                .createdByName(createdByName)
                .updatedBy(draft.getUpdatedBy())
                .updatedAt(draft.getUpdatedAt())
                .submittedBy(draft.getSubmittedBy())
                .submittedAt(draft.getSubmittedAt())
                .build();
    }

    public TemplateVersionSummaryDTO toVersionSummary(ActiveTemplate template) {
        return new TemplateVersionSummaryDTO(template.getId(), template.getTemplateId(), template.getVersion(),
                template.getDescription(), template.getStatus(), template.getCreatedBy(), template.getCreatedAt(),
                template.getActivatedAt(), template.getActivatedBy(), template.getDeactivatedAt(),
                template.getDeactivatedBy(), template.getDraftId());
    }

    public AdminUserResponseDTO toAdminUser(AdminUser user) {
        return AdminUserResponseDTO.builder()
                .username(user.getUsername())
                .displayName(user.getDisplayName())
                .email(user.getEmail())
                .roles(roles(user.getRoles()))
                .status(user.getStatus())
                .passwordSet(user.getPasswordHash() != null)
                .passwordChangeRequired(user.isPasswordChangeRequired())
                .lastLoginAt(user.getLastLoginAt())
                .lockedUntil(user.getLockedUntil())
                .lockVersion(user.getLockVersion())
                .createdBy(user.getCreatedBy())
                .createdAt(user.getCreatedAt())
                .updatedBy(user.getUpdatedBy())
                .updatedAt(user.getUpdatedAt())
                .disabledAt(user.getDisabledAt())
                .build();
    }

    public static SourceVersionDTO toSource(ActiveTemplate source) {
        return source == null ? null : new SourceVersionDTO(source.getTemplateId(), source.getVersion());
    }

    public static VerificationDTO verification(DraftTemplate draft) {
        return new VerificationDTO(draft.getTemplateHtmlVerificationStatus(), draft.getMappingJsonVerificationStatus(),
                draft.getContractJsonVerificationStatus());
    }

    // Stored mapping / contract text back to JSON. Text that isn't JSON (possible only for rows migrated from V1)
    // is sent as a JSON string so the author can still see and fix it.
    public JsonNode json(String text) {
        if (text == null) {
            return null;
        }
        try {
            return jsonMapper.readTree(text);
        } catch (JacksonException e) {
            return jsonMapper.getNodeFactory().stringNode(text);
        }
    }

    private static Set<AdminRole> roles(Set<AdminRole> roles) {
        return roles == null || roles.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(roles));
    }
}
