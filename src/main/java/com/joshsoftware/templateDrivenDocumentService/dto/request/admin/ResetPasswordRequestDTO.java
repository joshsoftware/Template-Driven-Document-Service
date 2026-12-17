package com.joshsoftware.templateDrivenDocumentService.dto.request.admin;

import com.joshsoftware.templateDrivenDocumentService.constants.AdminConstants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// POST /admin/users/{username}/reset-password: a USER_ADMIN sets a one-time password.
// The user's tokens stop working and they must change it at their next login. Never logged.
@Getter
@Setter
@NoArgsConstructor
public class ResetPasswordRequestDTO {

    @NotBlank(message = "newPassword is required")
    @Size(min = AdminConstants.PASSWORD_MIN_LENGTH, max = AdminConstants.PASSWORD_MAX_BYTES,
            message = "newPassword must be 12 to 72 characters")
    private String newPassword;
}
