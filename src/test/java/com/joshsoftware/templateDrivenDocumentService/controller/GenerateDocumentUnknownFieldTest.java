package com.joshsoftware.templateDrivenDocumentService.controller;

import com.joshsoftware.templateDrivenDocumentService.exception.handler.GlobalExceptionHandler;
import com.joshsoftware.templateDrivenDocumentService.service.DocumentGenerationService;
import com.joshsoftware.templateDrivenDocumentService.util.filter.RequestIdFilter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// A field the request DTO does not declare must be rejected, not silently dropped
// (spring.jackson.deserialization.fail-on-unknown-properties).
@WebMvcTest(GenerateDocumentController.class)
@Import({GlobalExceptionHandler.class, RequestIdFilter.class})
class GenerateDocumentUnknownFieldTest {

    private static final String URL = "/api/v1/generate-document";

    @MockitoBean
    private DocumentGenerationService documentGenerationService;

    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"templateId\":\"statement\",\"channel\":\"MOBILE\",\"version\":1,\"extraField\":1,\"payload\":{\"a\":1}}",
            "{\"templateId\":\"statement\",\"channel\":\"MOBILE\",\"version\":1,\"payload\":{\"a\":1},\"extraField\":null}",
            "{\"templateId\":\"statement\",\"channel\":\"MOBILE\",\"version\":1,\"TemplateId\":\"x\",\"payload\":{\"a\":1}}",
            "{\"templateId\":\"statement\",\"channel\":\"MOBILE\",\"version\":1,\"extraField\":1,\"extraField\":2,\"payload\":{\"a\":1}}"})
    void unknownTopLevelFieldGivesInvalidRequest(String body) throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));
        verify(documentGenerationService, never()).generate(any(), any());
    }

    // payload is free-form here; its fields are checked later against the template's data contract
    @Test
    void unknownFieldsInsidePayloadAreStillAccepted() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"templateId\":\"statement\",\"channel\":\"MOBILE\",\"version\":1,\"payload\":{\"anything\":1}}"))
                .andExpect(status().isOk());
    }
}
