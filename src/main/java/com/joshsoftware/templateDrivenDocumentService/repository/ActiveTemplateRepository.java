package com.joshsoftware.templateDrivenDocumentService.repository;

import com.joshsoftware.templateDrivenDocumentService.entity.ActiveTemplate;
import com.joshsoftware.templateDrivenDocumentService.enums.ActiveTemplateStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

// Published template versions. Rows are write-once (trg_active_templates_write_once); only the status changes.
public interface ActiveTemplateRepository extends JpaRepository<ActiveTemplate, UUID> {

    // (template_id, version) is unique
    Optional<ActiveTemplate> findByTemplateIdAndVersion(String templateId, Integer version, ActiveTemplateStatus status);

    // The version whatever its status: a new draft can be copied from an ACTIVE or an INACTIVE version
    Optional<ActiveTemplate> findByTemplateIdAndVersion(String templateId, Integer version);

    // Highest published version of the template, or 0 when it has none
    @Query("""
        select coalesce(max(t.version), 0)
        from ActiveTemplate t
        where t.templateId = :templateId
        and t.status = :status
        """)
    int findMaxVersion(@Param("templateId") String templateId, @Param("status") ActiveTemplateStatus status);

    // Highest version of the template whatever its status, or 0 when it has none.
    // Publishing numbers the next version from this, since (template_id, version) is unique across statuses.
    @Query("""
        select coalesce(max(t.version), 0)
        from ActiveTemplate t
        where t.templateId = :templateId
        """)
    int findHighestVersion(@Param("templateId") String templateId);

    // Locks every version of the template (SELECT ... FOR UPDATE), so publish, activate and deactivate
    // on one templateId run one after the other
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from ActiveTemplate t where t.templateId = :templateId order by t.version")
    List<ActiveTemplate> lockAllByTemplateId(@Param("templateId") String templateId);
}
