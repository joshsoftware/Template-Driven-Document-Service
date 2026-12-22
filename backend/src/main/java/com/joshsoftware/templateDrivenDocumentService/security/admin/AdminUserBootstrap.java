package com.joshsoftware.templateDrivenDocumentService.security.admin;

import com.joshsoftware.templateDrivenDocumentService.config.AdminProperties;
import com.joshsoftware.templateDrivenDocumentService.service.admin.AdminUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

// On an empty admin_users table nobody could create the first user (LLD v2 §1.5): at startup, when
// tdds.admin.bootstrap-user-admin is set and there is no ACTIVE USER_ADMIN, that user becomes one.
@Component
@RequiredArgsConstructor
public class AdminUserBootstrap implements ApplicationRunner {

    private final AdminProperties properties;
    private final AdminUserService adminUserService;

    @Override
    public void run(ApplicationArguments args) {
        if (properties.hasBootstrapUserAdmin()) {
            adminUserService.bootstrapUserAdmin(properties.bootstrapUserAdmin(), properties.bootstrapEmail(),
                    properties.bootstrapPassword());
        }
    }
}
