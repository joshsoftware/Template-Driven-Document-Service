package com.joshsoftware.templateDrivenDocumentService.dto.request.admin;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Body of approve (comment optional) and reject (comment required, checked by the service).
@Getter
@Setter
@NoArgsConstructor
public class ReviewDraftRequestDTO {

    @Size(max = 2000, message = "comment must be at most 2000 characters")
    private String comment;
}
