package com.joshsoftware.templateDrivenDocumentService.repository;

import com.joshsoftware.templateDrivenDocumentService.dto.StoredFileRef;
import com.joshsoftware.templateDrivenDocumentService.entity.ActiveTemplate;
import com.joshsoftware.templateDrivenDocumentService.entity.DocumentJob;
import com.joshsoftware.templateDrivenDocumentService.enums.ActiveTemplateStatus;
import com.joshsoftware.templateDrivenDocumentService.enums.JobStatus;
import com.joshsoftware.templateDrivenDocumentService.scheduler.DocumentCleanupScheduler;
import com.joshsoftware.templateDrivenDocumentService.scheduler.DocumentExpiryScheduler;
import com.joshsoftware.templateDrivenDocumentService.service.DocumentJobStateService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

// Runs the cleanup queries, and markCleanedUp with its @Audit, on real Postgres (CI service, or the local dev DB).
// Each test rolls back, and only the rows it creates are checked.
@SpringBootTest
@Transactional
class DocumentJobRepositoryCleanupTest {

    private static final int NO_LIMIT = 1_000;

    // Replaced so the schedules never run a sweep alongside a test
    @MockitoBean
    private DocumentExpiryScheduler expiryScheduler;
    @MockitoBean
    private DocumentCleanupScheduler cleanupScheduler;

    @Autowired
    private DocumentJobRepository jobs;
    @Autowired
    private ActiveTemplateRepository templates;
    @Autowired
    private DocumentJobStateService jobStateService;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private JdbcTemplate jdbc;

    private final LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.SECONDS);
    private ActiveTemplate template;

    @BeforeEach
    void setUp() {
        // Push rows already in the DB out of this test's way (rolled back with the test)
        jdbc.update("UPDATE document_jobs SET storage_path = NULL WHERE status IN ('EXPIRED', 'FAILED')");

        template = new ActiveTemplate();
        template.setTemplateId("cleanupTest" + UUID.randomUUID().toString().replace("-", ""));
        template.setDescription("Cleanup test");
        template.setVersion(1);
        template.setStatus(ActiveTemplateStatus.ACTIVE);
        template.setTemplateHtml("<html/>");
        template.setMappingJson("{}");
        template.setContractJson("{}");
        template.setCreatedAt(now.atOffset(ZoneOffset.UTC));
        templates.saveAndFlush(template);
    }

    @Test
    void candidatesAreExpiredOrFailedJobsWithAPathOldestFirst() {
        UUID failed = job(JobStatus.FAILED, true, now.minusMinutes(2));
        UUID expired = job(JobStatus.EXPIRED, true, now.minusMinutes(3));
        job(JobStatus.READY, true, now.minusMinutes(5));
        job(JobStatus.PROCESSING, true, null);
        job(JobStatus.EXPIRED, false, now.minusMinutes(5));
        job(JobStatus.FAILED, false, now.minusMinutes(5));

        List<StoredFileRef> candidates = jobs.findCleanupCandidates(NO_LIMIT);

        assertThat(candidates).extracting(StoredFileRef::getJobId).containsExactly(expired, failed);
        assertThat(candidates).extracting(StoredFileRef::getStoragePath).containsExactly(path(expired), path(failed));
    }

    @Test
    void candidatesAreAtMostTheLimit() {
        UUID oldest = job(JobStatus.EXPIRED, true, now.minusMinutes(3));
        UUID middle = job(JobStatus.EXPIRED, true, now.minusMinutes(2));
        job(JobStatus.EXPIRED, true, now.minusMinutes(1));

        assertThat(jobs.findCleanupCandidates(2)).extracting(StoredFileRef::getJobId).containsExactly(oldest, middle);
    }

    // Catches the query and the partial index drifting apart; seq scan off so a tiny table still uses the index
    @Test
    void candidateQueryUsesTheCleanupIndex() {
        jdbc.execute("SET LOCAL enable_seqscan = off");

        List<String> plan = jdbc.queryForList("""
                EXPLAIN SELECT id AS jobId, storage_path AS storagePath FROM document_jobs
                WHERE storage_path IS NOT NULL AND status IN ('EXPIRED', 'FAILED')
                ORDER BY completed_at
                LIMIT 100
                """, String.class);

        assertThat(String.join("\n", plan)).contains("idx_document_jobs_cleanup");
    }

    @Test
    void clearStoragePathOnlyClearsTheMatchingPath() {
        UUID failed = job(JobStatus.FAILED, true, now.minusMinutes(1));

        assertThat(jobs.clearStoragePath(failed, "other/" + failed + ".pdf")).isZero();
        assertThat(storagePath(failed)).isEqualTo(path(failed));

        assertThat(jobs.clearStoragePath(failed, path(failed))).isEqualTo(1);
        assertThat(storagePath(failed)).isNull();
        assertThat(status(failed)).isEqualTo("FAILED");
    }

    @Test
    void markCleanedUpClearsThePathWithOneCleanupAuditRow() {
        UUID expired = job(JobStatus.EXPIRED, true, now.minusMinutes(1));

        assertThat(jobStateService.markCleanedUp(expired, path(expired))).isEqualTo(1);
        entityManager.flush();

        assertThat(storagePath(expired)).isNull();
        assertThat(status(expired)).isEqualTo("EXPIRED");
        assertThat(auditRows(expired)).singleElement().satisfies(row -> {
            assertThat(row.get("action")).hasToString("CLEANUP");
            assertThat(row.get("outcome")).hasToString("SUCCESS");
            assertThat(row.get("channel")).isNull();
        });
        assertThat(jobs.findCleanupCandidates(NO_LIMIT)).isEmpty();
    }

    // Another instance cleaned it first: the @Audit condition writes no second row
    @Test
    void secondMarkCleanedUpWritesNoSecondAuditRow() {
        UUID expired = job(JobStatus.EXPIRED, true, now.minusMinutes(1));
        jobStateService.markCleanedUp(expired, path(expired));

        assertThat(jobStateService.markCleanedUp(expired, path(expired))).isZero();
        entityManager.flush();

        assertThat(auditRows(expired)).hasSize(1);
    }

    private UUID job(JobStatus status, boolean stored, LocalDateTime completedAt) {
        DocumentJob job = new DocumentJob();
        job.setId(UUID.randomUUID());
        job.setTemplate(template);
        job.setChannel("MOBILE");
        job.setStatus(status);
        job.setStoragePath(stored ? path(job.getId()) : null);
        job.setCreatedAt(now.minusDays(1));
        job.setCompletedAt(completedAt);
        jobs.saveAndFlush(job);
        return job.getId();
    }

    private static String path(UUID jobId) {
        return "cleanup-test/" + jobId + ".pdf";
    }

    // Read with JDBC, not JPA: the bulk update bypasses the persistence context
    private String storagePath(UUID jobId) {
        return jdbc.queryForObject("SELECT storage_path FROM document_jobs WHERE id = ?", String.class, jobId);
    }

    private String status(UUID jobId) {
        return jdbc.queryForObject("SELECT status::text FROM document_jobs WHERE id = ?", String.class, jobId);
    }

    private List<Map<String, Object>> auditRows(UUID jobId) {
        return jdbc.queryForList(
                "SELECT action::text AS action, outcome::text AS outcome, channel FROM audit_logs WHERE document_job_id = ?",
                jobId);
    }
}
