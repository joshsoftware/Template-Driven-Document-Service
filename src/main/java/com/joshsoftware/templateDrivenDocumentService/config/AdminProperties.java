package com.joshsoftware.templateDrivenDocumentService.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

// Template admin settings (tdds.admin.*), Template Admin LLD v2 §1.4, §1.5.
@Validated
@ConfigurationProperties(prefix = "tdds.admin")
public record AdminProperties(
        // Header the admin ingress sets after login, holding the admin_users.username.
        // The ingress must strip any value the client sends.
        @NotBlank @DefaultValue("X-Admin-User") String userHeader,
        // When set and there is no ACTIVE USER_ADMIN, this user is created (or enabled) with role USER_ADMIN
        // at startup. Leave unset after the first deployment.
        String bootstrapUserAdmin,
        // Upload limits for a draft's parts, in bytes (UTF-8)
        @Min(1) @DefaultValue("524288") int maxHtmlBytes,
        @Min(1) @DefaultValue("262144") int maxJsonBytes) {

    public boolean hasBootstrapUserAdmin() {
        return bootstrapUserAdmin != null && !bootstrapUserAdmin.isBlank();
    }
}
