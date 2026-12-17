package com.joshsoftware.templateDrivenDocumentService.dto.request.admin;

import com.joshsoftware.templateDrivenDocumentService.constants.AdminConstants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// POST /admin/auth/login. The password is never logged; the email only masked.
@Getter
@Setter
@NoArgsConstructor
public class LoginRequestDTO {

    @NotBlank(message = "email is required")
    @Size(max = AdminConstants.EMAIL_MAX_LENGTH, message = "email must be at most 254 characters")
    @Pattern(regexp = AdminConstants.EMAIL_PATTERN, message = "email must be a valid email address")
    private String email;

    // No length rule here: a wrong length is just a wrong password (401), not a hint about the rules
    @NotBlank(message = "password is required")
    @Size(max = 1024, message = "password is too long")
    private String password;
}
