package com.joshsoftware.templateDrivenDocumentService.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

// Data of POST /api/v1/builder/parse: every path in the upload, in document order
@Getter
@Builder
@AllArgsConstructor
public class ParseResponseDTO {

    private List<UploadFieldDTO> fields;
}
