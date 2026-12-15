package com.joshsoftware.templateDrivenDocumentService.repository;

import com.joshsoftware.templateDrivenDocumentService.entity.ActiveTemplate;
import com.joshsoftware.templateDrivenDocumentService.enums.ActiveTemplateStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

// Published template versions. Rows are write-once (trg_active_templates_write_once); only the status changes.
public interface ActiveTemplateRepository extends JpaRepository<ActiveTemplate, UUID> {

    // Generate path: the ACTIVE version of a template (one per template until publish exists)
    Optional<ActiveTemplate> findByTemplateIdAndStatus(String templateId, ActiveTemplateStatus status);
}
