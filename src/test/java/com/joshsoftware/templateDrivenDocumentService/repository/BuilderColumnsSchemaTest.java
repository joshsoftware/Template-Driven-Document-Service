package com.joshsoftware.templateDrivenDocumentService.repository;

import com.joshsoftware.templateDrivenDocumentService.scheduler.DocumentCleanupScheduler;
import com.joshsoftware.templateDrivenDocumentService.scheduler.DocumentExpiryScheduler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

// Checks V5 on real Postgres: builder inputs live on the draft only
@SpringBootTest
class BuilderColumnsSchemaTest {

    private static final List<String> BUILDER_COLUMNS =
            List.of("template_fields_json", "sample_payload", "raw_mapping_json", "template_metadata");

    private static final String COLUMNS_SQL = """
            SELECT column_name, data_type, is_nullable
            FROM information_schema.columns
            WHERE table_schema = current_schema() AND table_name = ? AND column_name IN (?, ?, ?, ?)
            """;

    // Replaced so the schedules never run a sweep alongside a test
    @MockitoBean
    private DocumentExpiryScheduler expiryScheduler;
    @MockitoBean
    private DocumentCleanupScheduler cleanupScheduler;

    @Autowired
    private JdbcTemplate jdbc;

    // All four are nullable TEXT on draft_templates
    @Test
    void draftTemplatesHasTheBuilderColumns() {
        List<Map<String, Object>> columns = builderColumns("draft_templates");

        assertThat(columns).extracting(c -> c.get("column_name"))
                .containsExactlyInAnyOrderElementsOf(BUILDER_COLUMNS);
        assertThat(columns).allSatisfy(c -> {
            assertThat(c.get("data_type")).isEqualTo("text");
            assertThat(c.get("is_nullable")).isEqualTo("YES");
        });
    }

    // active_templates is unchanged
    @Test
    void activeTemplatesHasNoBuilderColumns() {
        assertThat(builderColumns("active_templates")).isEmpty();
    }

    private List<Map<String, Object>> builderColumns(String table) {
        return jdbc.queryForList(COLUMNS_SQL, table,
                BUILDER_COLUMNS.get(0), BUILDER_COLUMNS.get(1), BUILDER_COLUMNS.get(2), BUILDER_COLUMNS.get(3));
    }
}
