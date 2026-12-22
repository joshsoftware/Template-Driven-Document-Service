package com.joshsoftware.templateDrivenDocumentService.repository;

import com.joshsoftware.templateDrivenDocumentService.entity.ActiveTemplate;
import com.joshsoftware.templateDrivenDocumentService.enums.ActiveTemplateStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

// Published template versions. Rows are write-once (trg_active_templates_write_once); only the status changes.
public interface ActiveTemplateRepository extends JpaRepository<ActiveTemplate, UUID> {

    // (template_id, version) is unique; empty when that version is not in the given status
    Optional<ActiveTemplate> findByTemplateIdAndVersionAndStatus(String templateId, Integer version,
                                                                 ActiveTemplateStatus status);

    // The version whatever its status: a new draft can be copied from an ACTIVE or an INACTIVE version
    Optional<ActiveTemplate> findByTemplateIdAndVersion(String templateId, Integer version);

    List<ActiveTemplate> findByTemplateIdOrderByVersionDesc(String templateId);

    List<ActiveTemplate> findByTemplateIdInOrderByTemplateIdAscVersionDesc(Collection<String> templateIds);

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

    // Transaction-scoped advisory lock on the templateId, released at commit or rollback. Unlike a row lock it
    // needs no rows, so it also covers the first publish of a template. Two templateIds whose hashes collide
    // just wait on each other. Selected from FROM so the query returns an int, not Postgres's void.
    @Query(value = "select 1 from pg_advisory_xact_lock(hashtext(:templateId))", nativeQuery = true)
    int lockTemplateId(@Param("templateId") String templateId);

    // Template overview: templateIds that match the text (templateId or description, any version)
    // and have at least one version in one of the statuses
    @Query(value = """
            select t.templateId from ActiveTemplate t
            where (lower(t.templateId) like :pattern or lower(t.description) like :pattern)
              and t.status in :statuses
            group by t.templateId
            order by t.templateId
            """,
            countQuery = """
            select count(distinct t.templateId) from ActiveTemplate t
            where (lower(t.templateId) like :pattern or lower(t.description) like :pattern)
              and t.status in :statuses
            """)
    Page<String> findTemplateIds(@Param("pattern") String pattern,
                                 @Param("statuses") Collection<ActiveTemplateStatus> statuses,
                                 Pageable pageable);
}
