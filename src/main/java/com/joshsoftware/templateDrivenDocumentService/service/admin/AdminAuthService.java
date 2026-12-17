package com.joshsoftware.templateDrivenDocumentService.service.admin;

import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.ChangePasswordRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.LoginRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.LoginResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminPrincipal;

// Admin login with email and password, and changing one's own password.
public interface AdminAuthService {

    // An access token for an ACTIVE user with this email and password. 401 INVALID_CREDENTIALS for anything else,
    // including a locked-out, disabled or password-less user, so the answer never tells whether an email exists
    LoginResponseDTO login(LoginRequestDTO request);

    // Replaces the caller's password and clears passwordChangeRequired. Revokes every token they had, so the
    // response carries a new one. 400 CURRENT_PASSWORD_INCORRECT, 400 WEAK_PASSWORD
    LoginResponseDTO changePassword(ChangePasswordRequestDTO request, AdminPrincipal principal);
}
