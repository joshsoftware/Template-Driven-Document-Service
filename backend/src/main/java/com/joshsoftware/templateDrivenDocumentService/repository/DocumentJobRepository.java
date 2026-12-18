package com.joshsoftware.templateDrivenDocumentService.repository;

import com.joshsoftware.templateDrivenDocumentService.dto.JobDownloadView;
import com.joshsoftware.templateDrivenDocumentService.dto.StoredFileRef;
import com.joshsoftware.templateDrivenDocumentService.entity.DocumentJob;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

// One row per generate request, keyed by jobId
public interface DocumentJobRepository extends JpaRepository<DocumentJob, UUID> {

    // Download lookup: job status, storage path, channel, template id and expiry in one query (no template HTML)
    @Query("""
            select new com.joshsoftware.templateDrivenDocumentService.dto.JobDownloadView(
                j.id, j.status, j.storagePath, j.channel, t.templateId, j.expiresAt)
            from DocumentJob j join j.template t
            where j.id = :jobId
            """)
    Optional<JobDownloadView> findDownloadView(@Param("jobId") UUID jobId);

    // Marks up to :limit READY jobs past expires_at (or without one) EXPIRED, each with one EXPIRE SUCCESS audit row,
    // in one statement; returns the number marked. Native: JPQL has no data-modifying CTE or SKIP LOCKED.
    // SKIP LOCKED lets several instances run it at once without waiting on or double-marking the same job.
    @Modifying
    @Query(nativeQuery = true, value = """
            WITH expired AS (
                UPDATE document_jobs SET status = 'EXPIRED'
                WHERE id IN (
                    SELECT id FROM document_jobs
                    WHERE status = 'READY' AND (expires_at IS NULL OR expires_at <= :now)
                    ORDER BY expires_at NULLS FIRST
                    LIMIT :limit
                    FOR UPDATE SKIP LOCKED)
                RETURNING id)
            INSERT INTO audit_logs (document_job_id, action, outcome, channel, created_at)
            SELECT id, CAST('EXPIRE' AS audit_action), CAST('SUCCESS' AS audit_outcome), NULL, :now FROM expired
            """)
    int markExpired(@Param("now") LocalDateTime now, @Param("limit") int limit);

    // EXPIRED or FAILED jobs still holding a PDF, oldest first; literal statuses so idx_document_jobs_cleanup applies
    @Query(nativeQuery = true, value = """
            SELECT id AS jobId, storage_path AS storagePath FROM document_jobs
            WHERE storage_path IS NOT NULL AND status IN ('EXPIRED', 'FAILED')
            ORDER BY completed_at
            LIMIT :limit
            """)
    List<StoredFileRef> findCleanupCandidates(@Param("limit") int limit);

    // Clears storage_path only if it still holds this path; 0 if another instance already cleared it
    @Modifying
    @Query("update DocumentJob j set j.storagePath = null where j.id = :id and j.storagePath = :storagePath")
    int clearStoragePath(@Param("id") UUID id, @Param("storagePath") String storagePath);
}
