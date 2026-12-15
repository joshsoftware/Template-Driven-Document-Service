package com.joshsoftware.templateDrivenDocumentService.service.admin.impl;

import com.joshsoftware.templateDrivenDocumentService.constants.AdminConstants;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.CurrentUserResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.entity.AdminUser;
import com.joshsoftware.templateDrivenDocumentService.enums.AdminRole;
import com.joshsoftware.templateDrivenDocumentService.enums.AdminUserStatus;
import com.joshsoftware.templateDrivenDocumentService.repository.AdminUserRepository;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminPrincipal;
import com.joshsoftware.templateDrivenDocumentService.service.admin.AdminUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.regex.Pattern;

// Admin users (Template Admin LLD v2 §1.5): the current user, and the first USER_ADMIN at startup.
// The bootstrap takes the admin_user_roles table lock first, so two instances starting together create one user admin.
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminUserServiceImpl implements AdminUserService {

    private static final Pattern USERNAME = Pattern.compile(AdminConstants.USERNAME_PATTERN);

    private final AdminUserRepository adminUserRepository;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    @Override
    public CurrentUserResponseDTO me(AdminPrincipal principal) {
        return new CurrentUserResponseDTO(principal.username(), principal.displayName(), principal.roles());
    }

    @Override
    public boolean bootstrapUserAdmin(String rawUsername) {
        String username = rawUsername.strip();
        if (!USERNAME.matcher(username).matches() || AdminConstants.MIGRATION_USER.equals(username)) {
            log.error("[AdminUserServiceImpl#bootstrapUserAdmin] bootstrap user admin name is not a valid username");
            return false;
        }
        Boolean changed = transactionTemplate.execute(status -> {
            adminUserRepository.lockRoles();
            if (adminUserRepository.countActiveWithRole(AdminRole.USER_ADMIN) > 0) {
                return false;
            }
            OffsetDateTime now = now();
            AdminUser user = adminUserRepository.lockByUsername(username).orElseGet(() -> {
                AdminUser created = new AdminUser();
                created.setUsername(username);
                created.setDisplayName(username);
                created.setCreatedBy(AdminConstants.BOOTSTRAP_ACTOR);
                created.setCreatedAt(now);
                return created;
            });
            user.setStatus(AdminUserStatus.ACTIVE);
            user.setDisabledAt(null);
            user.getRoles().add(AdminRole.USER_ADMIN);
            touch(user, AdminConstants.BOOTSTRAP_ACTOR);
            adminUserRepository.saveAndFlush(user);
            return true;
        });
        if (Boolean.TRUE.equals(changed)) {
            log.warn("[AdminUserServiceImpl#bootstrapUserAdmin] made {} an ACTIVE USER_ADMIN; "
                    + "unset tdds.admin.bootstrap-user-admin now", username);
        }
        return Boolean.TRUE.equals(changed);
    }

    private void touch(AdminUser user, String actor) {
        user.setUpdatedBy(actor);
        user.setUpdatedAt(now());
    }

    private OffsetDateTime now() {
        return OffsetDateTime.now(clock);
    }
}
