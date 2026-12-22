package com.joshsoftware.templateDrivenDocumentService.config;

import com.joshsoftware.templateDrivenDocumentService.constants.AdminConstants;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminAuthInterceptor;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminPrincipalArgumentResolver;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminUserResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

// Puts every /api/v1/admin/** request but login through AdminAuthInterceptor
// (access token -> admin_users -> role check)
// and lets admin controllers take the AdminPrincipal as a parameter.
// The resolver is looked up lazily: web slice tests of other controllers load this class without any repository.
@Configuration
@RequiredArgsConstructor
public class AdminWebConfig implements WebMvcConfigurer {

    private final ObjectProvider<AdminUserResolver> adminUserResolver;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new AdminAuthInterceptor(adminUserResolver))
                .addPathPatterns(AdminConstants.ADMIN_BASE_PATH + "/**")
                .excludePathPatterns(AdminConstants.LOGIN_PATH);
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(new AdminPrincipalArgumentResolver());
    }
}
