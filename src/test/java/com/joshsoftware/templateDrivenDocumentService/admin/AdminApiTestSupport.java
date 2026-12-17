package com.joshsoftware.templateDrivenDocumentService.admin;

import com.joshsoftware.templateDrivenDocumentService.entity.AdminUser;
import com.joshsoftware.templateDrivenDocumentService.enums.AdminRole;
import com.joshsoftware.templateDrivenDocumentService.enums.AdminUserStatus;
import com.joshsoftware.templateDrivenDocumentService.repository.AdminUserRepository;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminPasswordHasher;
import com.joshsoftware.templateDrivenDocumentService.security.admin.JwtTokenProvider;
import com.joshsoftware.templateDrivenDocumentService.scheduler.DocumentExpiryScheduler;
import com.joshsoftware.templateDrivenDocumentService.support.Fixtures;
import com.joshsoftware.templateDrivenDocumentService.support.TestTemplateInliner;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.time.OffsetDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Shared setup for the admin API tests (Template Admin LLD v2 §8): runs the whole app on real Postgres with MockMvc.
// Every test runs in one transaction that is rolled back, so it leaves nothing behind.
// Each test gets its own users and templateId (random suffix), so tests never see each other's rows.
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
abstract class AdminApiTestSupport {

    static final String ADMIN = "/api/v1/admin";
    static final String LOGIN = ADMIN + "/auth/login";

    static final String HTML = TestTemplateInliner.inlinedStatementTemplate();
    static final JsonNode MAPPING = Fixtures.json("mapping.json");
    static final JsonNode CONTRACT = Fixtures.json("contract.json");
    static final JsonNode PAYLOAD = Fixtures.json("samples/payload-complete.json");

    @MockitoBean
    private DocumentExpiryScheduler scheduler;

    @Autowired
    MockMvc mvc;
    @Autowired
    JsonMapper json;
    @Autowired
    AdminUserRepository users;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    JwtTokenProvider tokenProvider;
    @Autowired
    AdminPasswordHasher passwordHasher;
    @PersistenceContext
    EntityManager entityManager;

    final String suffix = UUID.randomUUID().toString().substring(0, 8);
    final String templateId = "stmt" + suffix;
    final String maker = "maker." + suffix;
    final String maker2 = "maker2." + suffix;
    final String checker = "checker." + suffix;
    final String makerChecker = "both." + suffix;
    final String userAdmin = "uadmin." + suffix;
    final String disabled = "disabled." + suffix;

    @BeforeEach
    void createUsers() {
        user(maker, AdminUserStatus.ACTIVE, AdminRole.MAKER);
        user(maker2, AdminUserStatus.ACTIVE, AdminRole.MAKER);
        user(checker, AdminUserStatus.ACTIVE, AdminRole.CHECKER);
        user(makerChecker, AdminUserStatus.ACTIVE, AdminRole.MAKER, AdminRole.CHECKER);
        user(userAdmin, AdminUserStatus.ACTIVE, AdminRole.USER_ADMIN);
        user(disabled, AdminUserStatus.DISABLED, AdminRole.MAKER);
    }

    // ---- draft workflow steps ----

    String createPassingDraft(String user) throws Exception {
        return createDraft(user, newDraftBody());
    }

    String createDraft(String user, ObjectNode body) throws Exception {
        return body(as(user, post(ADMIN + "/drafts"), body).andExpect(status().isCreated()))
                .at("/data/draftId").asString();
    }

    void submit(String user, String draftId) throws Exception {
        submit(user, draftId, 0);
    }

    void submit(String user, String draftId, int lockVersion) throws Exception {
        as(user, post(ADMIN + "/drafts/" + draftId + "/submit"), lockVersion(lockVersion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stage").value("IN_REVIEW"))
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andExpect(jsonPath("$.data.submittedBy").value(user));
    }

    // Maker builds and submits, checker approves and publishes
    void publishNewTemplate(String id) throws Exception {
        String draftId = createDraft(maker, newDraftBody(id));
        submit(maker, draftId);
        as(checker, post(ADMIN + "/drafts/" + draftId + "/approve"), null).andExpect(status().isOk());
        as(checker, post(ADMIN + "/drafts/" + draftId + "/publish"), null).andExpect(status().isOk());
    }

    // ---- request bodies ----

    ObjectNode newDraftBody() {
        return newDraftBody(templateId);
    }

    ObjectNode newDraftBody(String id) {
        ObjectNode body = json.createObjectNode().put("templateId", id).put("description", "Account statement")
                .put("templateHtml", HTML);
        body.set("mapping", MAPPING);
        body.set("contract", CONTRACT);
        return body;
    }

    ObjectNode copyBody(String id, int version) {
        ObjectNode body = json.createObjectNode();
        body.putObject("copyFrom").put("templateId", id).put("version", version);
        return body;
    }

    ObjectNode saveBody(String description, String html, int lockVersion) {
        ObjectNode body = json.createObjectNode().put("description", description).put("templateHtml", html)
                .put("lockVersion", lockVersion);
        body.set("mapping", MAPPING);
        body.set("contract", CONTRACT);
        return body;
    }

    ObjectNode userUpdate(String email, String displayName, int lockVersion, AdminRole... roles) {
        ObjectNode body = json.createObjectNode().put("email", email).put("displayName", displayName)
                .put("lockVersion", lockVersion);
        ArrayNode array = body.putArray("roles");
        for (AdminRole role : roles) {
            array.add(role.name());
        }
        return body;
    }

    ObjectNode lockVersion(int lockVersion) {
        return json.createObjectNode().put("lockVersion", lockVersion);
    }

    ObjectNode comment(String comment) {
        return json.createObjectNode().put("comment", comment);
    }

    ObjectNode payload() {
        ObjectNode body = json.createObjectNode();
        body.set("payload", PAYLOAD);
        return body;
    }

    // ---- plumbing ----

    ObjectNode login(String email, String password) {
        return json.createObjectNode().put("email", email).put("password", password);
    }

    // The request as the admin user, with a valid access token for their current token_version
    // (as if they had just logged in), and a JSON body when given
    ResultActions as(String user, MockHttpServletRequestBuilder request, JsonNode body) throws Exception {
        return withToken(token(user), request, body);
    }

    ResultActions withToken(String token, MockHttpServletRequestBuilder request, JsonNode body) throws Exception {
        request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        return mvc.perform(request);
    }

    String token(String user) {
        List<Integer> version = jdbc.queryForList("SELECT token_version FROM admin_users WHERE username = ?",
                Integer.class, user);
        return tokenProvider.issue(user, version.isEmpty() ? 0 : version.getFirst()).value();
    }

    static String email(String username) {
        return username + "@example.test";
    }

    // Gives the user a password they chose themselves (no change required)
    void setPassword(String username, String password) {
        sql("UPDATE admin_users SET password_hash = ?, password_change_required = FALSE WHERE username = ?",
                passwordHasher.hash(password), username);
    }

    // Plain SQL, then drop the persistence context: the whole test is one transaction, so the next request would
    // otherwise see the cached entities from before the update
    void sql(String sql, Object... args) {
        entityManager.flush();
        jdbc.update(sql, args);
        entityManager.clear();
    }

    JsonNode body(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString());
    }

    void user(String username, AdminUserStatus status, AdminRole... roles) {
        AdminUser user = new AdminUser();
        user.setUsername(username);
        user.setDisplayName(username);
        user.setEmail(email(username));
        user.setStatus(status);
        user.setDisabledAt(status == AdminUserStatus.DISABLED ? OffsetDateTime.now() : null);
        user.getRoles().addAll(roles.length == 0 ? EnumSet.noneOf(AdminRole.class) : EnumSet.of(roles[0], roles));
        user.setCreatedBy("test");
        user.setCreatedAt(OffsetDateTime.now());
        user.setUpdatedBy("test");
        user.setUpdatedAt(OffsetDateTime.now());
        users.saveAndFlush(user);
    }

    // Leaves userAdmin as the only active USER_ADMIN (rolled back with the test)
    void makeUserAdminTheOnlyOne() {
        jdbc.update("UPDATE admin_users SET status = 'DISABLED', disabled_at = NOW() WHERE status = 'ACTIVE' "
                + "AND username <> ? AND id IN (SELECT user_id FROM admin_user_roles WHERE role = 'USER_ADMIN')",
                userAdmin);
    }

    int count(String sql, Object... args) {
        Integer n = jdbc.queryForObject(sql, Integer.class, args);
        return n == null ? 0 : n;
    }
}
