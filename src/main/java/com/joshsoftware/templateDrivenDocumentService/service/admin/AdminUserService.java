package com.joshsoftware.templateDrivenDocumentService.service.admin;

import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.CurrentUserResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminPrincipal;

// Admin users and their roles (Template Admin LLD v2 §1.5).
public interface AdminUserService {

    CurrentUserResponseDTO me(AdminPrincipal principal);

    // Startup: makes the user an ACTIVE USER_ADMIN when no active USER_ADMIN exists. Returns whether it changed anything.
    boolean bootstrapUserAdmin(String username);
}
