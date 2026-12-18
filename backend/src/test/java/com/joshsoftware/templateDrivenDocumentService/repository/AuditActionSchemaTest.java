package com.joshsoftware.templateDrivenDocumentService.repository;

import com.joshsoftware.templateDrivenDocumentService.enums.AuditAction;
import com.joshsoftware.templateDrivenDocumentService.scheduler.DocumentCleanupScheduler;
import com.joshsoftware.templateDrivenDocumentService.scheduler.DocumentExpiryScheduler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// Checks the migrated schema on real Postgres (CI service, or the local dev DB).
@SpringBootTest
class AuditActionSchemaTest {

    // Replaced so the schedules never run a sweep alongside a test
    @MockitoBean
    private DocumentExpiryScheduler expiryScheduler;
    @MockitoBean
    private DocumentCleanupScheduler cleanupScheduler;

    @Autowired
    private JdbcTemplate jdbc;

    // The Java enum and the audit_action type must hold the same names in the same order
    @Test
    void auditActionMatchesTheDatabaseType() {
        List<String> dbValues = jdbc.queryForList(
                "SELECT unnest(enum_range(NULL::audit_action))::text", String.class);

        assertThat(dbValues).containsExactlyElementsOf(
                Arrays.stream(AuditAction.values()).map(Enum::name).toList());
    }

    @Test
    void cleanupIndexExistsOnDocumentJobs() {
        Integer count = jdbc.queryForObject(
                "SELECT count(*) FROM pg_indexes WHERE tablename = 'document_jobs' AND indexname = ?",
                Integer.class, "idx_document_jobs_cleanup");

        assertThat(count).isEqualTo(1);
    }
}
