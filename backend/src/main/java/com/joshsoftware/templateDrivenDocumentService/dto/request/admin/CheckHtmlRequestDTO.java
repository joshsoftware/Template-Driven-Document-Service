package com.joshsoftware.templateDrivenDocumentService.dto.request.admin;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// POST /admin/builder/check-html: the HTML rules on a template, with no draft.
@Getter
@Setter
@NoArgsConstructor
public class CheckHtmlRequestDTO {

    @NotNull(message = "templateHtml is required")
    private String templateHtml;
}
