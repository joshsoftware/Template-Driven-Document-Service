package com.joshsoftware.templateDrivenDocumentService.dto.response.admin;

import com.joshsoftware.templateDrivenDocumentService.enums.AdminRole;

import java.util.Set;

// GET /admin/me: the caller and their roles, so the UI can show or hide actions.
public record CurrentUserResponseDTO(String username, String displayName, Set<AdminRole> roles) {
}
