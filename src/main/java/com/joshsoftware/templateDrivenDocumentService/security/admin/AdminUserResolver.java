package com.joshsoftware.templateDrivenDocumentService.security.admin;

import com.joshsoftware.templateDrivenDocumentService.config.AdminProperties;
import com.joshsoftware.templateDrivenDocumentService.constants.AdminConstants;
import com.joshsoftware.templateDrivenDocumentService.entity.AdminUser;
import com.joshsoftware.templateDrivenDocumentService.exception.AdminUserNotAllowedException;
import com.joshsoftware.templateDrivenDocumentService.exception.AdminUserRequiredException;
import com.joshsoftware.templateDrivenDocumentService.repository.AdminUserRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

// Who is calling (Template Admin LLD v2 §1.4, §1.5): the trusted header set by the admin ingress,
// looked up in admin_users on every request. No cache, so disabling a user or removing a role
// takes effect on their next request.
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminUserResolver {

    private static final Pattern USERNAME = Pattern.compile(AdminConstants.USERNAME_PATTERN);

    private final AdminProperties properties;
    private final AdminUserRepository adminUserRepository;

    // 401 ADMIN_USER_REQUIRED without the header; 403 ADMIN_USER_NOT_ALLOWED for an unknown or DISABLED user
    public AdminPrincipal resolve(HttpServletRequest request) {
        String header = properties.userHeader();
        String raw = request.getHeader(header);
        if (raw == null || raw.isBlank()) {
            throw new AdminUserRequiredException(header);
        }
        String username = raw.strip();
        if (!USERNAME.matcher(username).matches()) {
            // Not a username we could have registered; don't echo it into the logs
            throw new AdminUserNotAllowedException("<invalid, length=" + username.length() + ">");
        }
        AdminUser user = adminUserRepository.findByUsername(username)
                .filter(AdminUser::isActive)
                .orElseThrow(() -> new AdminUserNotAllowedException(username));
        return new AdminPrincipal(user.getUsername(), user.getDisplayName(), user.getRoles());
    }
}
