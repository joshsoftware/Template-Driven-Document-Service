package com.joshsoftware.templateDrivenDocumentService.dto.request.admin;

import com.joshsoftware.templateDrivenDocumentService.constants.AdminConstants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// POST /admin/auth/change-password: the caller replaces their own password. Neither value is ever logged.
@Getter
@Setter
@NoArgsConstructor
public class ChangePasswordRequestDTO {

    @NotBlank(message = "currentPassword is required")
    @Size(max = 1024, message = "currentPassword is too long")
    private String currentPassword;

    @NotBlank(message = "newPassword is required")
    @Size(min = AdminConstants.PASSWORD_MIN_LENGTH, max = AdminConstants.PASSWORD_MAX_BYTES,
            message = "newPassword must be 12 to 72 characters")
    private String newPassword;
}
