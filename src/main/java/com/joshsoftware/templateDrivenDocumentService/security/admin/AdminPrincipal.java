package com.joshsoftware.templateDrivenDocumentService.security.admin;

import com.joshsoftware.templateDrivenDocumentService.enums.AdminRole;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

// The admin user behind the current request: registered, ACTIVE, with the roles they held when it started.
public record AdminPrincipal(String username, String displayName, Set<AdminRole> roles) {

    public AdminPrincipal {
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(displayName, "displayName");
        roles = roles == null || roles.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(roles));
    }

    public boolean hasRole(AdminRole role) {
        return roles.contains(role);
    }

    public boolean hasAnyRole(AdminRole... wanted) {
        return Arrays.stream(wanted).anyMatch(roles::contains);
    }
}
