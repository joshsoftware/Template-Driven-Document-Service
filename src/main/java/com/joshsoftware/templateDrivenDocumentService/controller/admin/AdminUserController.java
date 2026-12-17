package com.joshsoftware.templateDrivenDocumentService.controller.admin;

import com.joshsoftware.templateDrivenDocumentService.constants.AdminConstants;
import com.joshsoftware.templateDrivenDocumentService.dto.ApiResponse;
import com.joshsoftware.templateDrivenDocumentService.dto.PageResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.CreateAdminUserRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.ResetPasswordRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.UpdateAdminUserRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.AdminUserResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.CurrentUserResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.enums.AdminRole;
import com.joshsoftware.templateDrivenDocumentService.enums.AdminUserStatus;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminPrincipal;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AllowedBeforePasswordChange;
import com.joshsoftware.templateDrivenDocumentService.security.admin.RequiresRole;
import com.joshsoftware.templateDrivenDocumentService.service.admin.AdminUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Current user and admin user management (Template Admin LLD v2 §1.5, §5). /users needs USER_ADMIN.
@Slf4j
@RestController
@RequestMapping(AdminConstants.ADMIN_BASE_PATH)
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserService adminUserService;

    @GetMapping("/me")
    @AllowedBeforePasswordChange
    public ResponseEntity<ApiResponse<CurrentUserResponseDTO>> me(AdminPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success("Current admin user", adminUserService.me(principal)));
    }

    @GetMapping("/users")
    @RequiresRole(AdminRole.USER_ADMIN)
    public ResponseEntity<ApiResponse<PageResponseDTO<AdminUserResponseDTO>>> listUsers(
            @RequestParam(required = false) AdminUserStatus status,
            @RequestParam(required = false) AdminRole role,
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Admin users",
                adminUserService.list(status, role, query, page, size)));
    }

    @PostMapping("/users")
    @RequiresRole(AdminRole.USER_ADMIN)
    public ResponseEntity<ApiResponse<AdminUserResponseDTO>> createUser(
            @Valid @RequestBody CreateAdminUserRequestDTO request, AdminPrincipal principal) {
        log.info("[AdminUserController#createUser] start username={}", request.getUsername());
        AdminUserResponseDTO user = adminUserService.create(request, principal);
        log.info("[AdminUserController#createUser] end username={}", user.username());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created("User created", user));
    }

    @GetMapping("/users/{username}")
    @RequiresRole(AdminRole.USER_ADMIN)
    public ResponseEntity<ApiResponse<AdminUserResponseDTO>> getUser(@PathVariable String username) {
        return ResponseEntity.ok(ApiResponse.success("Admin user", adminUserService.get(username)));
    }

    @PutMapping("/users/{username}")
    @RequiresRole(AdminRole.USER_ADMIN)
    public ResponseEntity<ApiResponse<AdminUserResponseDTO>> updateUser(
            @PathVariable String username,
            @Valid @RequestBody UpdateAdminUserRequestDTO request,
            AdminPrincipal principal) {
        log.info("[AdminUserController#updateUser] start username={}", username);
        AdminUserResponseDTO user = adminUserService.update(username, request, principal);
        log.info("[AdminUserController#updateUser] end username={}", username);
        return ResponseEntity.ok(ApiResponse.success("User updated", user));
    }

    @PostMapping("/users/{username}/disable")
    @RequiresRole(AdminRole.USER_ADMIN)
    public ResponseEntity<ApiResponse<AdminUserResponseDTO>> disableUser(
            @PathVariable String username,
            AdminPrincipal principal) {
        log.info("[AdminUserController#disableUser] start username={}", username);
        AdminUserResponseDTO user = adminUserService.disable(username, principal);
        log.info("[AdminUserController#disableUser] end username={}", username);
        return ResponseEntity.ok(ApiResponse.success("User disabled", user));
    }

    @PostMapping("/users/{username}/reset-password")
    @RequiresRole(AdminRole.USER_ADMIN)
    public ResponseEntity<ApiResponse<AdminUserResponseDTO>> resetPassword(
            @PathVariable String username,
            @Valid @RequestBody ResetPasswordRequestDTO request,
            AdminPrincipal principal) {
        log.info("[AdminUserController#resetPassword] start username={}", username);
        AdminUserResponseDTO user = adminUserService.resetPassword(username, request, principal);
        log.info("[AdminUserController#resetPassword] end username={}", username);
        return ResponseEntity.ok(ApiResponse.success("Password reset", user));
    }

    @PostMapping("/users/{username}/enable")
    @RequiresRole(AdminRole.USER_ADMIN)
    public ResponseEntity<ApiResponse<AdminUserResponseDTO>> enableUser(
            @PathVariable String username,
            AdminPrincipal principal) {
        log.info("[AdminUserController#enableUser] start username={}", username);
        AdminUserResponseDTO user = adminUserService.enable(username, principal);
        log.info("[AdminUserController#enableUser] end username={}", username);
        return ResponseEntity.ok(ApiResponse.success("User enabled", user));
    }
}
