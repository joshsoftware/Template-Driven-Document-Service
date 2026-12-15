package com.joshsoftware.templateDrivenDocumentService.controller;

import com.joshsoftware.templateDrivenDocumentService.exception.handler.GlobalExceptionHandler;
import com.joshsoftware.templateDrivenDocumentService.service.DocumentGenerationService;
import com.joshsoftware.templateDrivenDocumentService.util.filter.RequestIdFilter;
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

// A repeated JSON key must be rejected, not resolved by keeping the last value
// (spring.jackson.read.strict-duplicate-detection).
@WebMvcTest(GenerateDocumentController.class)
@Import({GlobalExceptionHandler.class, RequestIdFilter.class})
class GenerateDocumentDuplicateKeyTest {

    @MockitoBean
    private DocumentGenerationService documentGenerationService;

    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"templateId\":\"statement\",\"channel\":\"MOBILE\",\"version\":1,\"channel\":\"MOBILE\",\"version\":1,\"payload\":{\"a\":1}}",
            "{\"templateId\":\"statement\",\"channel\":\"MOBILE\",\"version\":1,\"channel\":\"NET_BANKING\",\"payload\":{\"a\":1}}",
            "{\"templateId\":\"statement\",\"templateId\":\"other\",\"channel\":\"MOBILE\",\"version\":1,\"payload\":{\"a\":1}}",
            "{\"templateId\":\"statement\",\"channel\":\"MOBILE\",\"version\":1,\"payload\":{\"a\":1},\"payload\":{\"b\":2}}",
            "{\"templateId\":\"statement\",\"channel\":\"MOBILE\",\"version\":1,\"payload\":{\"a\":1,\"a\":2}}",
            "{\"templateId\":\"statement\",\"channel\":\"MOBILE\",\"version\":1,\"payload\":{\"x\":{\"a\":1,\"a\":2}}}"})
    void duplicateKeyGivesInvalidRequest(String body) throws Exception {
        mockMvc.perform(post("/api/v1/generate-document").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));
        verify(documentGenerationService, never()).generate(any(), any());
    }
}
