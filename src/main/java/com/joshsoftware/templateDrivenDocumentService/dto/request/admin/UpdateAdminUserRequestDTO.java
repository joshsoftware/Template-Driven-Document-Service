package com.joshsoftware.templateDrivenDocumentService.dto.request.admin;

import com.joshsoftware.templateDrivenDocumentService.constants.AdminConstants;
import com.joshsoftware.templateDrivenDocumentService.enums.AdminRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Set;

// PUT /admin/users/{username}: replaces the display name, login email and the whole role set.
@Getter
@Setter
@NoArgsConstructor
public class UpdateAdminUserRequestDTO {

    @NotBlank(message = "displayName is required")
    @Size(max = 150, message = "displayName must be at most 150 characters")
    private String displayName;

    @NotBlank(message = "email is required")
    @Size(max = AdminConstants.EMAIL_MAX_LENGTH, message = "email must be at most 254 characters")
    @Pattern(regexp = AdminConstants.EMAIL_PATTERN, message = "email must be a valid email address")
    private String email;

    @NotNull(message = "roles is required")
    private Set<AdminRole> roles;

    @NotNull(message = "lockVersion is required")
    private Integer lockVersion;
}
