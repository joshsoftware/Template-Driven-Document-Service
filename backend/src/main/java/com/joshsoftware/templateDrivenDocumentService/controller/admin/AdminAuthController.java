package com.joshsoftware.templateDrivenDocumentService.controller.admin;

import com.joshsoftware.templateDrivenDocumentService.constants.AdminConstants;
import com.joshsoftware.templateDrivenDocumentService.dto.ApiResponse;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.ChangePasswordRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.LoginRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.LoginResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminPrincipal;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AllowedBeforePasswordChange;
import com.joshsoftware.templateDrivenDocumentService.service.admin.AdminAuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Admin login and password change. Login is the one admin endpoint that needs no access token
// (AdminWebConfig leaves it out of AdminAuthInterceptor). Entry / exit is logged by the service, without secrets.
@RestController
@RequestMapping(AdminConstants.AUTH_PATH)
@RequiredArgsConstructor
public class AdminAuthController {

    private final AdminAuthService adminAuthService;

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponseDTO>> login(@Valid @RequestBody LoginRequestDTO request) {
        return ResponseEntity.ok(ApiResponse.success("Logged in", adminAuthService.login(request)));
    }

    @PostMapping("/change-password")
    @AllowedBeforePasswordChange
    public ResponseEntity<ApiResponse<LoginResponseDTO>> changePassword(
            @Valid @RequestBody ChangePasswordRequestDTO request, AdminPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success("Password changed",
                adminAuthService.changePassword(request, principal)));
    }
}
