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

// POST /admin/users. The username is the value the admin ingress will send; it can never change.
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

    @NotEmpty(message = "roles must name at least one role")
    private Set<AdminRole> roles;
}
