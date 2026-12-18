package com.joshsoftware.templateDrivenDocumentService.repository;

import com.joshsoftware.templateDrivenDocumentService.entity.DraftTemplate;
import com.joshsoftware.templateDrivenDocumentService.enums.DraftTemplateStage;
import com.joshsoftware.templateDrivenDocumentService.enums.DraftTemplateStatus;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

// Filters for GET /admin/drafts. A null filter is left out.
public final class DraftTemplateSpecifications {

    private DraftTemplateSpecifications() {
    }

    public static Specification<DraftTemplate> filter(DraftTemplateStage stage, DraftTemplateStatus status,
                                                      String templateId, String createdBy) {
        List<Specification<DraftTemplate>> specs = new ArrayList<>();
        if (stage != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("stage"), stage));
        }
        if (status != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        if (templateId != null && !templateId.isBlank()) {
            specs.add((root, query, cb) -> cb.equal(root.get("templateId"), templateId));
        }
        if (createdBy != null && !createdBy.isBlank()) {
            specs.add((root, query, cb) -> cb.equal(root.get("createdBy"), createdBy));
        }
        return Specification.allOf(specs);
    }
}
