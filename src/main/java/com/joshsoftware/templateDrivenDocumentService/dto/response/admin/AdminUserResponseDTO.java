package com.joshsoftware.templateDrivenDocumentService.dto.response.admin;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.joshsoftware.templateDrivenDocumentService.enums.AdminRole;
import com.joshsoftware.templateDrivenDocumentService.enums.AdminUserStatus;
import lombok.Builder;

import java.time.OffsetDateTime;
import java.util.Set;

// An admin user as user admins see it. Never the password hash: only whether one is set.
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AdminUserResponseDTO(
        String username,
        String displayName,
        String email,
        Set<AdminRole> roles,
        AdminUserStatus status,
        boolean passwordSet,
        boolean passwordChangeRequired,
        OffsetDateTime lastLoginAt,
        OffsetDateTime lockedUntil,
        int lockVersion,
        String createdBy,
        OffsetDateTime createdAt,
        String updatedBy,
        OffsetDateTime updatedAt,
        OffsetDateTime disabledAt) {
}
