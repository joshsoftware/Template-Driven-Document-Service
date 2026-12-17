package com.joshsoftware.templateDrivenDocumentService.mapper;

import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.AdminUserResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.entity.AdminUser;
import com.joshsoftware.templateDrivenDocumentService.enums.AdminRole;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.Set;

// Entity -> response DTO for the template admin API. Never returns entities.
@Component
public class AdminDtoMapper {

    public AdminUserResponseDTO toAdminUser(AdminUser user) {
        return AdminUserResponseDTO.builder()
                .username(user.getUsername())
                .displayName(user.getDisplayName())
                .email(user.getEmail())
                .roles(roles(user.getRoles()))
                .status(user.getStatus())
                .passwordSet(user.getPasswordHash() != null)
                .passwordChangeRequired(user.isPasswordChangeRequired())
                .lastLoginAt(user.getLastLoginAt())
                .lockedUntil(user.getLockedUntil())
                .lockVersion(user.getLockVersion())
                .createdBy(user.getCreatedBy())
                .createdAt(user.getCreatedAt())
                .updatedBy(user.getUpdatedBy())
                .updatedAt(user.getUpdatedAt())
                .disabledAt(user.getDisabledAt())
                .build();
    }

    private static Set<AdminRole> roles(Set<AdminRole> roles) {
        return roles == null || roles.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(roles));
    }
}
