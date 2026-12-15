package com.joshsoftware.templateDrivenDocumentService.dto.request.admin;

import com.joshsoftware.templateDrivenDocumentService.enums.AdminRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Set;

// PUT /admin/users/{username}: replaces the display name and the whole role set.
@Getter
@Setter
@NoArgsConstructor
public class UpdateAdminUserRequestDTO {

    @NotBlank(message = "displayName is required")
    @Size(max = 150, message = "displayName must be at most 150 characters")
    private String displayName;

    @NotNull(message = "roles is required")
    private Set<AdminRole> roles;

    @NotNull(message = "lockVersion is required")
    private Integer lockVersion;
}
