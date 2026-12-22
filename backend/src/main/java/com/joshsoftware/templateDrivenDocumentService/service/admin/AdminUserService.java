package com.joshsoftware.templateDrivenDocumentService.service.admin;

import com.joshsoftware.templateDrivenDocumentService.dto.PageResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.CreateAdminUserRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.ResetPasswordRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.UpdateAdminUserRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.AdminUserResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.CurrentUserResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.enums.AdminRole;
import com.joshsoftware.templateDrivenDocumentService.enums.AdminUserStatus;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminPrincipal;

// Admin users and their roles (Template Admin LLD v2 §1.5).
public interface AdminUserService {

    CurrentUserResponseDTO me(AdminPrincipal principal);

    PageResponseDTO<AdminUserResponseDTO> list(AdminUserStatus status, AdminRole role, String query, int page, int size);

    AdminUserResponseDTO get(String username);

    // 409 USER_EXISTS for a username that exists, 409 EMAIL_EXISTS for an email another user has, 400 WEAK_PASSWORD
    AdminUserResponseDTO create(CreateAdminUserRequestDTO request, AdminPrincipal actor);

    // Replaces display name and roles. 403 SELF_ROLE_CHANGE on own roles, 409 LAST_USER_ADMIN, 409 USER_CHANGED
    AdminUserResponseDTO update(String username, UpdateAdminUserRequestDTO request, AdminPrincipal actor);

    // 403 SELF_ROLE_CHANGE on self, 409 LAST_USER_ADMIN, 409 INVALID_STATE_TRANSITION when already DISABLED
    AdminUserResponseDTO disable(String username, AdminPrincipal actor);

    // 409 INVALID_STATE_TRANSITION when already ACTIVE, or for the migration system user
    AdminUserResponseDTO enable(String username, AdminPrincipal actor);

    // Sets a one-time password: the user's tokens stop working, and they must change it at their next login.
    // Also lifts a login lock-out. 404 USER_NOT_FOUND, 400 WEAK_PASSWORD
    AdminUserResponseDTO resetPassword(String username, ResetPasswordRequestDTO request, AdminPrincipal actor);

    // Startup: makes the user an ACTIVE USER_ADMIN when no active USER_ADMIN exists, giving them the email and
    // one-time password when set. Changes nothing unless the user ends up with both.
    // Returns whether it changed anything.
    boolean bootstrapUserAdmin(String username, String email, String password);
}
