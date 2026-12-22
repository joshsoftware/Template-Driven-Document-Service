package com.joshsoftware.templateDrivenDocumentService.admin;

import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.UpdateAdminUserRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.enums.AdminRole;
import com.joshsoftware.templateDrivenDocumentService.exception.LastUserAdminException;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminPrincipal;
import com.joshsoftware.templateDrivenDocumentService.service.admin.AdminUserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.node.ObjectNode;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Admin user management (Template Admin LLD v2 §1.5): /users and its guard rails.
class AdminUserApiTest extends AdminApiTestSupport {

    @Autowired
    private AdminUserService adminUserService;

    @Test
    void onlyUserAdminsManageUsers() throws Exception {
        as(maker, get(ADMIN + "/users"), null)
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.errorCode").value("ROLE_REQUIRED"));
        as(checker, post(ADMIN + "/users/" + maker + "/disable"), null)
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.errorCode").value("ROLE_REQUIRED"));
    }

    @Test
    void userAdminManagesUsersWithGuardRails() throws Exception {
        String newUser = "new." + suffix;
        ObjectNode create = json.createObjectNode().put("username", newUser).put("displayName", "New User")
                .put("email", "New." + suffix + "@Example.TEST").put("initialPassword", "initial-password-1");
        create.putArray("roles").add("CHECKER");
        as(userAdmin, post(ADMIN + "/users"), create)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.roles[0]").value("CHECKER"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.email").value(email(newUser)))
                .andExpect(jsonPath("$.data.passwordSet").value(true))
                .andExpect(jsonPath("$.data.passwordChangeRequired").value(true))
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.data.createdBy").value(userAdmin));
        as(userAdmin, post(ADMIN + "/users"), create)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.errorCode").value("USER_EXISTS"));
        create.put("username", "other." + suffix);
        as(userAdmin, post(ADMIN + "/users"), create)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.errorCode").value("EMAIL_EXISTS"));
        create.put("username", "short." + suffix).put("email", "short." + suffix + "@example.test")
                .put("initialPassword", "too-short");
        as(userAdmin, post(ADMIN + "/users"), create)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));
        // The new user can see who they are, but must change the one-time password before anything else
        as(newUser, get(ADMIN + "/me"), null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.passwordChangeRequired").value(true));

        // Own roles and status are off limits; own display name is not
        as(userAdmin, put(ADMIN + "/users/" + userAdmin), userUpdate(email(userAdmin), "Me", 0, AdminRole.USER_ADMIN, AdminRole.CHECKER))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.errorCode").value("SELF_ROLE_CHANGE"));
        as(userAdmin, post(ADMIN + "/users/" + userAdmin + "/disable"), null)
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.errorCode").value("SELF_ROLE_CHANGE"));
        as(userAdmin, put(ADMIN + "/users/" + userAdmin), userUpdate(email(userAdmin), "Renamed admin", 0, AdminRole.USER_ADMIN))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.displayName").value("Renamed admin"));

        as(userAdmin, put(ADMIN + "/users/" + newUser), userUpdate(email(newUser), "New User", 5, AdminRole.MAKER))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.errorCode").value("USER_CHANGED"));
        as(userAdmin, put(ADMIN + "/users/" + newUser), userUpdate(email(maker), "New User", 0, AdminRole.MAKER))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.errorCode").value("EMAIL_EXISTS"));
        as(userAdmin, put(ADMIN + "/users/" + newUser), userUpdate(email(newUser), "New User", 0, AdminRole.MAKER))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.roles[0]").value("MAKER"));

        as(userAdmin, post(ADMIN + "/users/" + newUser + "/disable"), null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("DISABLED"));
        as(newUser, get(ADMIN + "/me"), null)
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.errorCode").value("ADMIN_USER_NOT_ALLOWED"));
        as(userAdmin, post(ADMIN + "/users/" + newUser + "/disable"), null)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.errorCode").value("INVALID_STATE_TRANSITION"));
        as(userAdmin, post(ADMIN + "/users/" + newUser + "/enable"), null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("ACTIVE"));

        as(userAdmin, post(ADMIN + "/users/migration/enable"), null)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.errorCode").value("INVALID_STATE_TRANSITION"));
        as(userAdmin, get(ADMIN + "/users/nobody." + suffix), null)
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.errorCode").value("USER_NOT_FOUND"));
        // MAKER: maker, maker2, makerChecker, disabled and newUser
        as(userAdmin, get(ADMIN + "/users").param("role", "MAKER").param("query", suffix), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(5));
    }

    // Through the API the caller is itself an active USER_ADMIN, so this guard only bites when two changes race
    // (AdminConcurrencyTest); here a caller that is no longer a user admin stands in for the other side of the race.
    @Test
    void lastActiveUserAdminCannotBeRemoved() {
        makeUserAdminTheOnlyOne();
        AdminPrincipal formerAdmin = new AdminPrincipal("former." + suffix, "Former", Set.of(AdminRole.USER_ADMIN));

        assertThatThrownBy(() -> adminUserService.disable(userAdmin, formerAdmin))
                .isInstanceOf(LastUserAdminException.class);
        UpdateAdminUserRequestDTO dropRole = new UpdateAdminUserRequestDTO();
        dropRole.setDisplayName("Admin");
        dropRole.setEmail(email(userAdmin));
        dropRole.setRoles(Set.of(AdminRole.MAKER));
        dropRole.setLockVersion(0);
        assertThatThrownBy(() -> adminUserService.update(userAdmin, dropRole, formerAdmin))
                .isInstanceOf(LastUserAdminException.class);
    }
}
