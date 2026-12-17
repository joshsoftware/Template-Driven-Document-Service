package com.joshsoftware.templateDrivenDocumentService.security.admin;

import com.joshsoftware.templateDrivenDocumentService.constants.AdminConstants;
import com.joshsoftware.templateDrivenDocumentService.entity.AdminUser;
import com.joshsoftware.templateDrivenDocumentService.exception.AdminUserNotAllowedException;
import com.joshsoftware.templateDrivenDocumentService.exception.AdminUserRequiredException;
import com.joshsoftware.templateDrivenDocumentService.exception.InvalidTokenException;
import com.joshsoftware.templateDrivenDocumentService.repository.AdminUserRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

// Who is calling: the access token from POST /auth/login, sent as "Authorization: Bearer <token>".
// The user is looked up in admin_users on every request, with no cache: disabling a user, removing a role,
// or changing / resetting a password (which raises token_version) takes effect on their next request.
@Component
@RequiredArgsConstructor
public class AdminUserResolver {

    private final JwtTokenProvider tokenProvider;
    private final AdminUserRepository adminUserRepository;

    // 401 ADMIN_USER_REQUIRED without a token, 401 INVALID_TOKEN for a bad, expired or revoked one,
    // 403 ADMIN_USER_NOT_ALLOWED for a user who is gone or DISABLED
    public AdminPrincipal resolve(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || header.isBlank()) {
            throw new AdminUserRequiredException("no Authorization header");
        }
        String prefix = AdminConstants.BEARER_PREFIX;
        if (!header.regionMatches(true, 0, prefix, 0, prefix.length())) {
            throw new InvalidTokenException("not a Bearer token");
        }
        TokenClaims claims = tokenProvider.verify(header.substring(prefix.length()).strip())
                .orElseThrow(() -> new InvalidTokenException("malformed, forged or expired"));
        AdminUser user = adminUserRepository.findByUsername(claims.username())
                .filter(AdminUser::isActive)
                .orElseThrow(() -> new AdminUserNotAllowedException(claims.username()));
        if (user.getTokenVersion() != claims.tokenVersion()) {
            throw new InvalidTokenException("revoked username=" + user.getUsername());
        }
        return new AdminPrincipal(user.getUsername(), user.getDisplayName(), user.getEmail(), user.getRoles(),
                user.isPasswordChangeRequired());
    }
}
