package com.joshsoftware.templateDrivenDocumentService.dto.response.admin;

import com.joshsoftware.templateDrivenDocumentService.enums.AdminRole;

import java.util.Set;

// GET /admin/me: the caller and their roles, so the UI can show or hide actions.
// passwordChangeRequired: the UI must send the user to change their password; nothing else is allowed until then.
public record CurrentUserResponseDTO(String username, String displayName, String email, Set<AdminRole> roles,
                                     boolean passwordChangeRequired) {
}
