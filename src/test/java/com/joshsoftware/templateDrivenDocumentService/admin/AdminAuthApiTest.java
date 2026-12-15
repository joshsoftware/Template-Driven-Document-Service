package com.joshsoftware.templateDrivenDocumentService.admin;

import com.joshsoftware.templateDrivenDocumentService.service.admin.AdminUserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Who may call the admin API (Template Admin LLD v2 §1.4, §1.5): the trusted user header, admin_users, bootstrap.
class AdminAuthApiTest extends AdminApiTestSupport {

    @Autowired
    private AdminUserService adminUserService;

    @Test
    void adminCallsNeedARegisteredActiveUser() throws Exception {
        mvc.perform(get(ADMIN + "/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("ADMIN_USER_REQUIRED"));
        mvc.perform(get(ADMIN + "/me").header(USER_HEADER, "nobody." + suffix))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ADMIN_USER_NOT_ALLOWED"));
        mvc.perform(get(ADMIN + "/me").header(USER_HEADER, "not a username!"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ADMIN_USER_NOT_ALLOWED"));
        mvc.perform(get(ADMIN + "/me").header(USER_HEADER, disabled))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ADMIN_USER_NOT_ALLOWED"));
        mvc.perform(get(ADMIN + "/me").header(USER_HEADER, makerChecker))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value(makerChecker))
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
    void bootstrapMakesAUserAdminOnlyWhenThereIsNone() throws Exception {
        String boot = "boot." + suffix;
        assertThat(adminUserService.bootstrapUserAdmin(boot)).as("a user admin already exists").isFalse();

        jdbc.update("UPDATE admin_users SET status = 'DISABLED', disabled_at = NOW() WHERE status = 'ACTIVE' "
                + "AND id IN (SELECT user_id FROM admin_user_roles WHERE role = 'USER_ADMIN')");
        assertThat(adminUserService.bootstrapUserAdmin(boot)).isTrue();
        as(boot, get(ADMIN + "/me"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roles[0]").value("USER_ADMIN"));
        assertThat(adminUserService.bootstrapUserAdmin("other." + suffix)).isFalse();
        assertThat(adminUserService.bootstrapUserAdmin("migration")).isFalse();
    }
}
