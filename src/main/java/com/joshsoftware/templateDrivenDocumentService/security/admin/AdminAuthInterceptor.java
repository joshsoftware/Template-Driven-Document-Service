package com.joshsoftware.templateDrivenDocumentService.security.admin;

import com.joshsoftware.templateDrivenDocumentService.constants.AdminConstants;
import com.joshsoftware.templateDrivenDocumentService.constants.MdcConstants;
import com.joshsoftware.templateDrivenDocumentService.exception.PasswordChangeRequiredException;
import com.joshsoftware.templateDrivenDocumentService.exception.RoleRequiredException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;

// Runs before every admin handler except login: resolves the admin user from the access token (401 / 403),
// stores the principal on the request, sends a user who must change their password only to
// @AllowedBeforePasswordChange handlers (403 PASSWORD_CHANGE_REQUIRED), and checks the handler's
// @RequiresRole (403 ROLE_REQUIRED). Exceptions thrown here reach
// GlobalExceptionHandler like any controller exception. Registered by AdminWebConfig.
@RequiredArgsConstructor
public class AdminAuthInterceptor implements HandlerInterceptor {

    private final ObjectProvider<AdminUserResolver> resolver;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod method)) {
            // Unknown admin URLs still need a user, so they can't be used to probe without one
            resolver.getObject().resolve(request);
            return true;
        }
        AdminPrincipal principal = resolver.getObject().resolve(request);
        request.setAttribute(AdminConstants.PRINCIPAL_ATTRIBUTE, principal);
        MDC.put(MdcConstants.ADMIN_USER, principal.username());

        if (principal.passwordChangeRequired()
                && !AnnotatedElementUtils.hasAnnotation(method.getMethod(), AllowedBeforePasswordChange.class)) {
            throw new PasswordChangeRequiredException(principal.username());
        }
        RequiresRole required = requiredRole(method);
        if (required != null && !principal.hasAnyRole(required.value())) {
            throw new RoleRequiredException(principal.username(), Arrays.toString(required.value()));
        }
        return true;
    }

    // Method annotation first, then the controller's
    private static RequiresRole requiredRole(HandlerMethod method) {
        RequiresRole onMethod = AnnotatedElementUtils.findMergedAnnotation(method.getMethod(), RequiresRole.class);
        return onMethod != null ? onMethod
                : AnnotatedElementUtils.findMergedAnnotation(method.getBeanType(), RequiresRole.class);
    }
}
