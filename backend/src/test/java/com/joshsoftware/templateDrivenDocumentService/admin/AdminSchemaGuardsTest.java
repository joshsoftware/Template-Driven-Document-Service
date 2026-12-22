package com.joshsoftware.templateDrivenDocumentService.admin;

import com.joshsoftware.templateDrivenDocumentService.scheduler.DocumentExpiryScheduler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// The database guards of V2 (Template Admin LLD v2 §2.2, tests §8), on real Postgres.
// Each test makes at most one refused statement (Postgres aborts the transaction after it) and rolls back.
@SpringBootTest
@Transactional
class AdminSchemaGuardsTest {

    @MockitoBean
    private DocumentExpiryScheduler scheduler;

    @Autowired
    private JdbcTemplate jdbc;

    private final String suffix = UUID.randomUUID().toString().substring(0, 8);
    private final String maker = "guard.maker." + suffix;
    private final String checker = "guard.checker." + suffix;
    private final String templateId = "guard" + suffix;

    @BeforeEach
    void users() {
        for (String user : new String[]{maker, checker}) {
            jdbc.update("INSERT INTO admin_users (username, display_name, created_by, updated_by) VALUES (?, ?, 't', 't')",
                    user, user);
        }
    }

    @Test
    void stageAndStatusMustMatch() {
        assertRefused(() -> jdbc.update("""
                INSERT INTO draft_templates (template_id, stage, status, created_by, updated_by)
                VALUES (?, 'IN_PROGRESS', 'SAVED', ?, ?)""", templateId, maker, maker),
                "ck_draft_templates_stage_status");
    }

    @Test
    void inReviewNeedsEveryPartToPass() {
        assertRefused(() -> jdbc.update("""
                INSERT INTO draft_templates (template_id, description, template_html, mapping_json, contract_json,
                                             stage, status, created_by, updated_by)
                VALUES (?, 'd', 'h', '{}', '{}', 'IN_REVIEW', 'DRAFT', ?, ?)""", templateId, maker, maker),
                "ck_draft_templates_ready");
    }

    @Test
    void reviewerIsNeverTheCreator() {
        UUID id = inReviewDraft();
        assertRefused(() -> jdbc.update("UPDATE draft_templates SET reviewed_by = created_by WHERE id = ?", id),
                "ck_draft_templates_reviewer_not_creator");
    }

    @Test
    void rejectionNeedsAComment() {
        UUID id = inReviewDraft();
        assertRefused(() -> jdbc.update("UPDATE draft_templates SET stage = 'IN_PROGRESS' WHERE id = ?", id),
                "a rejection needs a review_comment");
    }

    @Test
    void rejectionGoesBackToInProgressWithComments() {
        UUID id = inReviewDraft();
        jdbc.update("UPDATE draft_templates SET stage = 'IN_PROGRESS', review_comment = 'fix the header', "
                + "reviewed_by = ? WHERE id = ?", checker, id);
        assertThat(jdbc.queryForObject("SELECT stage::text FROM draft_templates WHERE id = ?", String.class, id))
                .isEqualTo("IN_PROGRESS");
        jdbc.update("UPDATE draft_templates SET template_html = 'fixed' WHERE id = ?", id);
    }

    @Test
    void contentIsFrozenInReview() {
        UUID id = inReviewDraft();
        assertRefused(() -> jdbc.update("UPDATE draft_templates SET template_html = 'other' WHERE id = ?", id),
                "can only be edited in IN_PROGRESS");
    }

    @Test
    void stageCannotSkipReview() {
        UUID id = inProgressDraft();
        assertRefused(() -> jdbc.update(
                        "UPDATE draft_templates SET stage = 'APPROVED', status = 'SAVED' WHERE id = ?", id),
                "is not allowed");
    }

    @Test
    void templateIdAndCreatorAreFixed() {
        UUID id = inProgressDraft();
        assertRefused(() -> jdbc.update("UPDATE draft_templates SET template_id = 'other' WHERE id = ?", id),
                "are fixed");
    }

    @Test
    void publishedDraftNeverChanges() {
        UUID id = inReviewDraft();
        jdbc.update("UPDATE draft_templates SET stage = 'APPROVED', status = 'SAVED', reviewed_by = ? WHERE id = ?",
                checker, id);
        jdbc.update("UPDATE draft_templates SET stage = 'PUBLISHED', status = 'ACTIVE' WHERE id = ?", id);
        assertRefused(() -> jdbc.update("UPDATE draft_templates SET review_comment = 'x' WHERE id = ?", id),
                "is published and cannot change");
    }

    @Test
    void everyActorIsARegisteredUser() {
        assertRefused(() -> jdbc.update("""
                INSERT INTO draft_templates (template_id, created_by, updated_by)
                VALUES (?, 'nobody.registered', 'nobody.registered')""", templateId),
                "fk_draft_templates_created_by");
    }

    @Test
    void severalOpenDraftsPerTemplate() {
        inProgressDraft();
        inProgressDraft();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM draft_templates WHERE template_id = ? AND stage <> 'PUBLISHED'",
                Integer.class, templateId)).isEqualTo(2);
    }

    @Test
    void activeVersionContentIsWriteOnce() {
        UUID id = activeVersion();
        assertRefused(() -> jdbc.update("UPDATE active_templates SET description = 'changed' WHERE id = ?", id),
                "is write-once");
    }

    @Test
    void activeVersionStatusCanChange() {
        UUID id = activeVersion();
        jdbc.update("UPDATE active_templates SET status = 'INACTIVE', deactivated_at = NOW() WHERE id = ?", id);
        assertThat(jdbc.queryForObject("SELECT status::text FROM active_templates WHERE id = ?", String.class, id))
                .isEqualTo("INACTIVE");
    }

    @Test
    void usernameIsFixed() {
        assertRefused(() -> jdbc.update("UPDATE admin_users SET username = 'renamed' WHERE username = ?", maker),
                "username is fixed");
    }

    @Test
    void usersAreNeverDeleted() {
        assertRefused(() -> jdbc.update("DELETE FROM admin_users WHERE username = ?", maker), "cannot be deleted");
    }

    @Test
    void disabledAtFollowsStatus() {
        assertRefused(() -> jdbc.update("UPDATE admin_users SET status = 'DISABLED' WHERE username = ?", maker),
                "ck_admin_users_disabled_at");
    }

    @Test
    void migrationSystemUserExistsDisabledWithoutRoles() {
        assertThat(jdbc.queryForObject("SELECT status::text FROM admin_users WHERE username = 'migration'",
                String.class)).isEqualTo("DISABLED");
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM admin_user_roles r JOIN admin_users u ON u.id = r.user_id
                WHERE u.username = 'migration'""", Integer.class)).isZero();
    }

    private UUID inProgressDraft() {
        return jdbc.queryForObject("""
                INSERT INTO draft_templates (template_id, created_by, updated_by) VALUES (?, ?, ?) RETURNING id""",
                UUID.class, templateId, maker, maker);
    }

    private UUID inReviewDraft() {
        return jdbc.queryForObject("""
                INSERT INTO draft_templates (template_id, description, template_html, mapping_json, contract_json,
                       template_html_verification_status, contract_json_verification_status,
                       mapping_json_verification_status, stage, status, created_by, updated_by, submitted_by)
                VALUES (?, 'd', 'h', '{}', '{}', 'PASS', 'PASS', 'PASS', 'IN_REVIEW', 'DRAFT', ?, ?, ?)
                RETURNING id""", UUID.class, templateId, maker, maker, maker);
    }

    private UUID activeVersion() {
        return jdbc.queryForObject("""
                INSERT INTO active_templates (template_id, description, version, status, template_html,
                                              contract_json, mapping_json, created_by)
                VALUES (?, 'd', 1, 'ACTIVE', 'h', '{}', '{}', ?) RETURNING id""", UUID.class, templateId, checker);
    }

    private static void assertRefused(Runnable statement, String reason) {
        assertThatThrownBy(statement::run).isInstanceOf(DataAccessException.class).hasMessageContaining(reason);
    }
}
