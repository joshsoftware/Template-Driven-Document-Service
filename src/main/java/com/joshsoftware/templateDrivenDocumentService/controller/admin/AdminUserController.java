package com.joshsoftware.templateDrivenDocumentService.controller.admin;

import com.joshsoftware.templateDrivenDocumentService.constants.AdminConstants;
import com.joshsoftware.templateDrivenDocumentService.dto.ApiResponse;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.CurrentUserResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminPrincipal;
import com.joshsoftware.templateDrivenDocumentService.service.admin.AdminUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// The current admin user (Template Admin LLD v2 §1.5, §5): the UI uses it to show or hide actions.
@RestController
@RequestMapping(AdminConstants.ADMIN_BASE_PATH)
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserService adminUserService;

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<CurrentUserResponseDTO>> me(AdminPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success("Current admin user", adminUserService.me(principal)));
    }
}
