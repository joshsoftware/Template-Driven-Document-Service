package com.joshsoftware.templateDrivenDocumentService.dto.request.admin;

import com.joshsoftware.templateDrivenDocumentService.constants.AdminConstants;
import com.joshsoftware.templateDrivenDocumentService.enums.AdminRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Set;

// POST /admin/users. The username is the fixed audit id (it can never change); the user logs in with email.
// initialPassword is one-time: the user must change it at first login. Never logged.
@Getter
@Setter
@NoArgsConstructor
public class CreateAdminUserRequestDTO {

    @NotBlank(message = "username is required")
    @Pattern(regexp = AdminConstants.USERNAME_PATTERN,
            message = "username must be 1 to 100 letters, digits, '.', '_', '@' or '-'")
    private String username;

    @NotBlank(message = "displayName is required")
    @Size(max = 150, message = "displayName must be at most 150 characters")
    private String displayName;

    @NotBlank(message = "email is required")
    @Size(max = AdminConstants.EMAIL_MAX_LENGTH, message = "email must be at most 254 characters")
    @Pattern(regexp = AdminConstants.EMAIL_PATTERN, message = "email must be a valid email address")
    private String email;

    @NotBlank(message = "initialPassword is required")
    @Size(min = AdminConstants.PASSWORD_MIN_LENGTH, max = AdminConstants.PASSWORD_MAX_BYTES,
            message = "initialPassword must be 12 to 72 characters")
    private String initialPassword;

    @NotEmpty(message = "roles must name at least one role")
    private Set<AdminRole> roles;
}
