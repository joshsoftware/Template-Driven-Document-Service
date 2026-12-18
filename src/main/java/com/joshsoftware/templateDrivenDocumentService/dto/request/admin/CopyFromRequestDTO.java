package com.joshsoftware.templateDrivenDocumentService.dto.request.admin;

import com.joshsoftware.templateDrivenDocumentService.constants.AdminConstants;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// The active version a new draft is copied from (ACTIVE or INACTIVE). Its templateId is carried over.
@Getter
@Setter
@NoArgsConstructor
public class CopyFromRequestDTO {

    @NotBlank(message = "templateId is required")
    @Pattern(regexp = AdminConstants.TEMPLATE_ID_PATTERN, message = "templateId must be 1 to 64 letters or digits")
    private String templateId;

    @NotNull(message = "version is required")
    @Min(value = 1, message = "version must be 1 or more")
    private Integer version;
}
