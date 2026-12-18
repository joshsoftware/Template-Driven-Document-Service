package com.joshsoftware.templateDrivenDocumentService.admin;

import com.joshsoftware.templateDrivenDocumentService.service.admin.AdminUserService;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.node.ObjectNode;

import java.time.Instant;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Who may call the admin API: email + password login, the access token, admin_users, password change, bootstrap.
class AdminAuthApiTest extends AdminApiTestSupport {

    private static final String PASSWORD = "correct-horse-battery";

    @Autowired
    private AdminUserService adminUserService;

    @Test
    void adminCallsNeedAValidTokenOfAnActiveUser() throws Exception {
        mvc.perform(get(ADMIN + "/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("ADMIN_USER_REQUIRED"));
        mvc.perform(get(ADMIN + "/me").header(HttpHeaders.AUTHORIZATION, "Basic " + maker))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("INVALID_TOKEN"));
        withToken("not.a.token", get(ADMIN + "/me"), null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("INVALID_TOKEN"));
        // Signed with someone else's key
        String forged = Jwts.builder().issuer("tdds-admin").subject(maker).claim("ver", 0)
                .expiration(Date.from(Instant.now().plusSeconds(600)))
                .signWith(Jwts.SIG.HS256.key().build()).compact();
        withToken(forged, get(ADMIN + "/me"), null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("INVALID_TOKEN"));
        as("nobody." + suffix, get(ADMIN + "/me"), null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ADMIN_USER_NOT_ALLOWED"));
        as(disabled, get(ADMIN + "/me"), null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ADMIN_USER_NOT_ALLOWED"));
        as(makerChecker, get(ADMIN + "/me"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value(makerChecker))
                .andExpect(jsonPath("$.data.email").value(email(makerChecker)))
                .andExpect(jsonPath("$.data.roles.length()").value(2));
    }

    // Unknown admin URLs need a user too, so they can't be used to probe without one
    @Test
    void unknownAdminPathStillNeedsAUser() throws Exception {
        mvc.perform(get(ADMIN + "/nothing-here"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("ADMIN_USER_REQUIRED"));
        as(maker, get(ADMIN + "/nothing-here"), null).andExpect(status().isNotFound());
    }

    @Test
    void loginGivesAWorkingToken() throws Exception {
        setPassword(maker, PASSWORD);
        // Email is matched case-insensitively
        String token = body(mvcLogin(email(maker).toUpperCase(), PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.expiresAt").exists())
                .andExpect(jsonPath("$.data.user.username").value(maker))
                .andExpect(jsonPath("$.data.user.passwordChangeRequired").value(false)))
                .at("/data/accessToken").asString();
        withToken(token, get(ADMIN + "/me"), null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.username").value(maker));
        assertThat(count("SELECT count(*) FROM admin_users WHERE username = ? AND last_login_at IS NOT NULL", maker))
                .isEqualTo(1);
    }

    // Unknown email, wrong password, disabled user or no password: the same 401, so emails can't be probed
    @Test
    void failedLoginsLookAlike() throws Exception {
        setPassword(maker, PASSWORD);
        setPassword(disabled, PASSWORD);
        String[][] attempts = {
                {email(maker), "wrong-password-123"},
                {"nobody." + suffix + "@example.test", PASSWORD},
                {email(disabled), PASSWORD},
                {email(checker), PASSWORD},  // no password set
        };
        for (String[] attempt : attempts) {
            mvcLogin(attempt[0], attempt[1])
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.errorCode").value("INVALID_CREDENTIALS"))
                    .andExpect(jsonPath("$.data").doesNotExist());
        }
        mvcLogin("not-an-email", PASSWORD)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));
    }

    @Test
    void repeatedWrongPasswordsLockTheUserOut() throws Exception {
        setPassword(maker, PASSWORD);
        for (int i = 0; i < 5; i++) {
            mvcLogin(email(maker), "wrong-password-" + i).andExpect(status().isUnauthorized());
        }
        // Locked: even the right password fails
        mvcLogin(email(maker), PASSWORD)
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.errorCode").value("INVALID_CREDENTIALS"));
        assertThat(count("SELECT count(*) FROM admin_users WHERE username = ? AND locked_until > NOW()", maker))
                .isEqualTo(1);

        sql("UPDATE admin_users SET locked_until = NOW() - INTERVAL '1 minute' WHERE username = ?", maker);
        mvcLogin(email(maker), PASSWORD).andExpect(status().isOk());

        // A good login resets the count: four more wrong ones do not lock
        for (int i = 0; i < 4; i++) {
            mvcLogin(email(maker), "wrong-password-" + i).andExpect(status().isUnauthorized());
        }
        mvcLogin(email(maker), PASSWORD).andExpect(status().isOk());
    }

    @Test
    void oneTimePasswordMustBeChangedFirst() throws Exception {
        String oldToken = token(maker);
        as(userAdmin, post(ADMIN + "/users/" + maker + "/reset-password"),
                json.createObjectNode().put("newPassword", "one-time-password-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.passwordChangeRequired").value(true));
        // The reset revoked every token the user had
        withToken(oldToken, get(ADMIN + "/me"), null)
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.errorCode").value("INVALID_TOKEN"));

        String oneTime = body(mvcLogin(email(maker), "one-time-password-1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.passwordChangeRequired").value(true)))
                .at("/data/accessToken").asString();
        withToken(oneTime, get(ADMIN + "/me"), null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.passwordChangeRequired").value(true));
        // Checked before the role: nothing else until the password is changed
        withToken(oneTime, get(ADMIN + "/users"), null)
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.errorCode").value("PASSWORD_CHANGE_REQUIRED"));

        withToken(oneTime, post(ADMIN + "/auth/change-password"), changePassword("wrong-current-1", PASSWORD))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("CURRENT_PASSWORD_INCORRECT"));
        withToken(oneTime, post(ADMIN + "/auth/change-password"),
                changePassword("one-time-password-1", "one-time-password-1"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errorCode").value("WEAK_PASSWORD"));
        String fresh = body(withToken(oneTime, post(ADMIN + "/auth/change-password"),
                changePassword("one-time-password-1", PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.passwordChangeRequired").value(false)))
                .at("/data/accessToken").asString();

        withToken(oneTime, get(ADMIN + "/me"), null)
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.errorCode").value("INVALID_TOKEN"));
        withToken(fresh, get(ADMIN + "/users"), null)
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.errorCode").value("ROLE_REQUIRED"));
        mvcLogin(email(maker), PASSWORD).andExpect(status().isOk());
        mvcLogin(email(maker), "one-time-password-1").andExpect(status().isUnauthorized());
    }

    @Test
    void bootstrapMakesAUserAdminOnlyWhenThereIsNone() throws Exception {
        String boot = "boot." + suffix;
        String bootEmail = email(boot);
        assertThat(adminUserService.bootstrapUserAdmin(boot, bootEmail, PASSWORD))
                .as("a user admin already exists").isFalse();

        jdbc.update("UPDATE admin_users SET status = 'DISABLED', disabled_at = NOW() WHERE status = 'ACTIVE' "
                + "AND id IN (SELECT user_id FROM admin_user_roles WHERE role = 'USER_ADMIN')");
        assertThat(adminUserService.bootstrapUserAdmin(boot, null, null))
                .as("a user admin nobody can log in as").isFalse();
        assertThat(adminUserService.bootstrapUserAdmin(boot, bootEmail, "too-short")).isFalse();
        assertThat(adminUserService.bootstrapUserAdmin(boot, email(maker), PASSWORD))
                .as("email of another user").isFalse();
        assertThat(count("SELECT count(*) FROM admin_users WHERE username = ?", boot)).isZero();

        assertThat(adminUserService.bootstrapUserAdmin(boot, bootEmail, PASSWORD)).isTrue();
        mvcLogin(bootEmail, PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.roles[0]").value("USER_ADMIN"))
                .andExpect(jsonPath("$.data.user.passwordChangeRequired").value(true));
        assertThat(adminUserService.bootstrapUserAdmin("other." + suffix, email("other." + suffix), PASSWORD))
                .isFalse();
        assertThat(adminUserService.bootstrapUserAdmin("migration", "migration@example.test", PASSWORD)).isFalse();
    }

    private ResultActions mvcLogin(String email, String password) throws Exception {
        return mvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(login(email, password))));
    }

    private ObjectNode changePassword(String current, String next) {
        return json.createObjectNode().put("currentPassword", current).put("newPassword", next);
    }
}
