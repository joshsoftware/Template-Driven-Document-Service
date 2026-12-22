package com.joshsoftware.templateDrivenDocumentService.controller;

import com.joshsoftware.templateDrivenDocumentService.dto.ApiResponse;
import com.joshsoftware.templateDrivenDocumentService.dto.request.GenerateMappingRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.GenerateMappingResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.ParseResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.RawMapping;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.structure.UploadSource;
import com.joshsoftware.templateDrivenDocumentService.service.BuilderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

// Mapping builder API. Uploads are read as raw text so StructureReader can catch duplicate keys
// and name the broken key; errors go to GlobalExceptionHandler.
@Slf4j
@RestController
@RequestMapping("/api/v1/builder")
@RequiredArgsConstructor
public class BuilderController {

    private static final String UPLOAD_PARSED_MESSAGE = "Upload parsed";
    private static final String MAPPING_GENERATED_MESSAGE = "Mapping generated";

    private final BuilderService builderService;

    // source=template_fields for the template fields JSON, source=sample_payload for the bank sample payload
    @PostMapping(value = "/parse", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<ParseResponseDTO>> parse(@RequestParam UploadSource source,
                                                               @RequestBody(required = false) String body) {
        long start = System.currentTimeMillis();
        int bytes = body == null ? 0 : body.getBytes(StandardCharsets.UTF_8).length;
        // Never log the body: a sample payload holds customer data
        log.info("[BuilderController#parse] start source={} bytes={}", source, bytes);

        ParseResponseDTO response = builderService.parse(source, body);

        log.info("[BuilderController#parse] end source={} fields={} durationMs={}",
                source, response.getFields().size(), System.currentTimeMillis() - start);
        return ResponseEntity.ok(ApiResponse.success(UPLOAD_PARSED_MESSAGE, response));
    }

    // The designer's picks -> mapping.json; a pick mapping.json cannot express gives 400 INVALID_MAPPING
    @PostMapping(value = "/generate", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<GenerateMappingResponseDTO>> generate(@RequestBody GenerateMappingRequestDTO request) {
        long start = System.currentTimeMillis();
        RawMapping raw = request.toRawMapping();
        // Counts only: paths are design data, kept out of the logs like the uploads
        log.info("[BuilderController#generate] start fields={} filters={}", raw.fields().size(), raw.filters().size());

        GenerateMappingResponseDTO response = builderService.generate(raw);

        log.info("[BuilderController#generate] end fields={} durationMs={}",
                raw.fields().size(), System.currentTimeMillis() - start);
        return ResponseEntity.ok(ApiResponse.success(MAPPING_GENERATED_MESSAGE, response));
    }
}
