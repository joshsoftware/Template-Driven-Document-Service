package com.joshsoftware.templateDrivenDocumentService.dto.request.admin;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Body of submit: the lockVersion the author last saw.
@Getter
@Setter
@NoArgsConstructor
public class LockVersionRequestDTO {

    @NotNull(message = "lockVersion is required")
    private Integer lockVersion;
}
