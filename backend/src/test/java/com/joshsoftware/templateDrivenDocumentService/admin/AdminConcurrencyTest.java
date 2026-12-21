package com.joshsoftware.templateDrivenDocumentService.admin;

import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.CreateDraftRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.enums.AdminRole;
import com.joshsoftware.templateDrivenDocumentService.exception.AppException;
import com.joshsoftware.templateDrivenDocumentService.enums.ErrorCode;
import com.joshsoftware.templateDrivenDocumentService.scheduler.DocumentExpiryScheduler;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminPrincipal;
import com.joshsoftware.templateDrivenDocumentService.service.admin.AdminUserService;
import com.joshsoftware.templateDrivenDocumentService.service.admin.DraftPublishService;
import com.joshsoftware.templateDrivenDocumentService.service.admin.DraftReviewService;
import com.joshsoftware.templateDrivenDocumentService.service.admin.DraftService;
import com.joshsoftware.templateDrivenDocumentService.support.Fixtures;
import com.joshsoftware.templateDrivenDocumentService.support.TestTemplateInliner;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

// Two admin calls at the same moment (Template Admin LLD v2 §4.6). Runs on committed rows, so it is not
// @Transactional; every row it makes is removed afterwards (users with their delete guard briefly off).
@SpringBootTest
class AdminConcurrencyTest {

    @MockitoBean
    private DocumentExpiryScheduler scheduler;

    @Autowired
    private DraftService draftService;
    @Autowired
    private DraftReviewService draftReviewService;
    @Autowired
    private DraftPublishService draftPublishService;
    @Autowired
    private AdminUserService adminUserService;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private TransactionTemplate tx;

    private final String suffix = UUID.randomUUID().toString().substring(0, 8);
    private final String templateId = "race" + suffix;
    private final List<String> usernames = new ArrayList<>();

    private AdminPrincipal maker1;
    private AdminPrincipal maker2;
    private AdminPrincipal checker1;
    private AdminPrincipal checker2;

    @BeforeEach
    void users() {
        maker1 = user("race.maker1." + suffix, AdminRole.MAKER);
        maker2 = user("race.maker2." + suffix, AdminRole.MAKER);
        checker1 = user("race.checker1." + suffix, AdminRole.CHECKER);
        checker2 = user("race.checker2." + suffix, AdminRole.CHECKER);
    }

    @AfterEach
    void cleanUp() {
        tx.executeWithoutResult(status -> {
            jdbc.update("DELETE FROM active_templates WHERE template_id = ?", templateId);
            jdbc.update("DELETE FROM draft_templates WHERE template_id = ?", templateId);
            jdbc.execute("ALTER TABLE admin_users DISABLE TRIGGER trg_admin_users_guard");
            for (String username : usernames) {
                jdbc.update("DELETE FROM admin_user_roles WHERE user_id = (SELECT id FROM admin_users WHERE username = ?)",
                        username);
                jdbc.update("DELETE FROM admin_users WHERE username = ?", username);
            }
            jdbc.execute("ALTER TABLE admin_users ENABLE TRIGGER trg_admin_users_guard");
        });
    }

    @Test
    void twoNewDraftsForOneTemplateBothSucceed() throws Exception {
        List<Outcome> outcomes = race(
                () -> draftService.create(newDraft(), maker1),
                () -> draftService.create(newDraft(), maker2));

        assertThat(outcomes).extracting(Outcome::error).containsExactly(null, null);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM draft_templates WHERE template_id = ?", Integer.class,
                templateId)).isEqualTo(2);
    }

    @Test
    void approveAndRejectAtOnceGiveOneConflict() throws Exception {
        String draftId = draftService.create(newDraft(), maker1).draftId().toString();
        draftReviewService.submit(draftId, 0, maker1);

        List<Outcome> outcomes = race(
                () -> draftReviewService.approve(draftId, null, checker1),
                () -> draftReviewService.reject(draftId, "Not yet", checker2));

        assertThat(outcomes).extracting(Outcome::error)
                .containsExactlyInAnyOrder(null, ErrorCode.INVALID_STATE_TRANSITION);
    }

    // The template has no versions yet, so there is no row to lock: the advisory lock on the templateId
    // makes the second publish wait and take version 2
    @Test
    void twoFirstPublishesOfOneTemplateTakeVersionsOneAndTwo() throws Exception {
        String first = approvedDraft(maker1, checker1);
        String second = approvedDraft(maker2, checker2);

        List<Outcome> outcomes = race(
                () -> draftPublishService.publish(first, checker1),
                () -> draftPublishService.publish(second, checker2));

        assertThat(outcomes).extracting(Outcome::error).containsExactly(null, null);
        assertThat(jdbc.queryForList("SELECT version FROM active_templates WHERE template_id = ? ORDER BY version",
                Integer.class, templateId)).containsExactly(1, 2);
    }

    @Test
    void twoUserAdminsDisablingEachOtherLeaveOne() throws Exception {
        assumeTrue(jdbc.queryForObject("""
                SELECT count(*) FROM admin_users u JOIN admin_user_roles r ON r.user_id = u.id
                WHERE u.status = 'ACTIVE' AND r.role = 'USER_ADMIN'""", Integer.class) == 0,
                "needs a database with no other active user admin");
        AdminPrincipal a = user("race.ua1." + suffix, AdminRole.USER_ADMIN);
        AdminPrincipal b = user("race.ua2." + suffix, AdminRole.USER_ADMIN);

        List<Outcome> outcomes = race(
                () -> adminUserService.disable(b.username(), a),
                () -> adminUserService.disable(a.username(), b));

        assertThat(outcomes).extracting(Outcome::error).containsExactlyInAnyOrder(null, ErrorCode.LAST_USER_ADMIN);
    }

    private String approvedDraft(AdminPrincipal maker, AdminPrincipal checker) {
        String draftId = draftService.create(newDraft(), maker).draftId().toString();
        draftReviewService.submit(draftId, 0, maker);
        draftReviewService.approve(draftId, null, checker);
        return draftId;
    }

    private CreateDraftRequestDTO newDraft() {
        CreateDraftRequestDTO request = new CreateDraftRequestDTO();
        request.setTemplateId(templateId);
        request.setDescription("Race");
        request.setTemplateHtml(TestTemplateInliner.inlinedStatementTemplate());
        request.setMapping(Fixtures.json("mapping.json"));
        request.setContract(Fixtures.json("contract.json"));
        return request;
    }

    // Starts both calls together and returns how each ended
    private static List<Outcome> race(Callable<?> first, Callable<?> second) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch go = new CountDownLatch(1);
        try {
            List<Future<Outcome>> futures = new ArrayList<>();
            for (Callable<?> call : List.of(first, second)) {
                futures.add(pool.submit(() -> {
                    go.await();
                    try {
                        call.call();
                        return new Outcome(null);
                    } catch (AppException e) {
                        return new Outcome(e.getErrorCode());
                    }
                }));
            }
            go.countDown();
            List<Outcome> outcomes = new ArrayList<>();
            for (Future<Outcome> f : futures) {
                outcomes.add(f.get());
            }
            return outcomes;
        } finally {
            pool.shutdownNow();
        }
    }

    private AdminPrincipal user(String username, AdminRole role) {
        jdbc.update("INSERT INTO admin_users (username, display_name, created_by, updated_by) VALUES (?, ?, 't', 't')",
                username, username);
        jdbc.update("INSERT INTO admin_user_roles (user_id, role) SELECT id, CAST(? AS admin_role) FROM admin_users "
                + "WHERE username = ?", role.name(), username);
        usernames.add(username);
        return new AdminPrincipal(username, username, Set.of(role));
    }

    private record Outcome(ErrorCode error) {
    }
}
