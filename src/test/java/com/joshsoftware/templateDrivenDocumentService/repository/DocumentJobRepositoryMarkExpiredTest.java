package com.joshsoftware.templateDrivenDocumentService.repository;

import com.joshsoftware.templateDrivenDocumentService.entity.DocumentJob;
import com.joshsoftware.templateDrivenDocumentService.entity.ActiveTemplate;
import com.joshsoftware.templateDrivenDocumentService.enums.JobStatus;
import com.joshsoftware.templateDrivenDocumentService.enums.ActiveTemplateStatus;
import com.joshsoftware.templateDrivenDocumentService.scheduler.DocumentCleanupScheduler;
import com.joshsoftware.templateDrivenDocumentService.scheduler.DocumentExpiryScheduler;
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

// Runs the native markExpired query on real Postgres (CI service, or the local dev DB).
// Each test rolls back, and only the rows it creates are checked.
@SpringBootTest
@Transactional
class DocumentJobRepositoryMarkExpiredTest {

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
    private JdbcTemplate jdbc;

    private final LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.SECONDS);
    private ActiveTemplate template;

    @BeforeEach
    void setUp() {
        // Push rows already in the DB out of this test's way (rolled back with the test)
        jdbc.update("UPDATE document_jobs SET expires_at = TIMESTAMPTZ '2999-01-01' WHERE status = 'READY'");

        template = new ActiveTemplate();
        template.setTemplateId("expiryTest" + UUID.randomUUID().toString().replace("-", ""));
        template.setDescription("Expiry test");
        template.setVersion(1);
        template.setStatus(ActiveTemplateStatus.ACTIVE);
        template.setTemplateHtml("<html/>");
        template.setMappingJson("{}");
        template.setContractJson("{}");
        template.setCreatedAt(now.atOffset(ZoneOffset.UTC));
        templates.saveAndFlush(template);
    }

    @Test
    void marksReadyJobsPastOrWithoutExpiryWithOneExpireAuditRowEach() {
        // A minute either side: a time zone slip in binding :now would show up here
        UUID past = job(JobStatus.READY, now.minusMinutes(1));
        UUID empty = job(JobStatus.READY, null);
        UUID future = job(JobStatus.READY, now.plusMinutes(1));
        UUID failed = job(JobStatus.FAILED, null);

        assertThat(jobs.markExpired(now, NO_LIMIT)).isEqualTo(2);

        assertThat(status(past)).isEqualTo("EXPIRED");
        assertThat(status(empty)).isEqualTo("EXPIRED");
        assertThat(status(future)).isEqualTo("READY");
        assertThat(status(failed)).isEqualTo("FAILED");
        for (UUID expired : new UUID[]{past, empty}) {
            assertThat(auditRows(expired)).singleElement().satisfies(row -> {
                assertThat(row.get("action")).hasToString("EXPIRE");
                assertThat(row.get("outcome")).hasToString("SUCCESS");
                assertThat(row.get("channel")).isNull();
            });
        }
        assertThat(auditRows(future)).isEmpty();
        assertThat(auditRows(failed)).isEmpty();
    }

    @Test
    void secondRunFindsNothing() {
        UUID past = job(JobStatus.READY, now.minusMinutes(1));
        jobs.markExpired(now, NO_LIMIT);

        assertThat(jobs.markExpired(now, NO_LIMIT)).isZero();
        assertThat(auditRows(past)).hasSize(1);
    }

    @Test
    void marksAtMostTheLimitPerRun() {
        job(JobStatus.READY, now.minusMinutes(3));
        job(JobStatus.READY, now.minusMinutes(2));
        job(JobStatus.READY, now.minusMinutes(1));

        assertThat(jobs.markExpired(now, 2)).isEqualTo(2);
        assertThat(jobs.markExpired(now, 2)).isEqualTo(1);
    }

    private UUID job(JobStatus status, LocalDateTime expiresAt) {
        DocumentJob job = new DocumentJob();
        job.setId(UUID.randomUUID());
        job.setTemplate(template);
        job.setChannel("MOBILE");
        job.setStatus(status);
        job.setStoragePath("expiry-test/" + job.getId() + ".pdf");
        job.setCreatedAt(now.minusDays(1));
        job.setExpiresAt(expiresAt);
        jobs.saveAndFlush(job);
        return job.getId();
    }

    // Read with JDBC, not JPA: the native update bypasses the persistence context
    private String status(UUID jobId) {
        return jdbc.queryForObject("SELECT status::text FROM document_jobs WHERE id = ?", String.class, jobId);
    }

    private List<Map<String, Object>> auditRows(UUID jobId) {
        return jdbc.queryForList(
                "SELECT action::text AS action, outcome::text AS outcome, channel FROM audit_logs WHERE document_job_id = ?",
                jobId);
    }
}
