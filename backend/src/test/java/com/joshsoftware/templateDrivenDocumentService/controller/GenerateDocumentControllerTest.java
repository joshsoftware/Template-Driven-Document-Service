package com.joshsoftware.templateDrivenDocumentService.controller;

import com.joshsoftware.templateDrivenDocumentService.constants.HeaderConstants;
import com.joshsoftware.templateDrivenDocumentService.dto.request.GenerateDocumentRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.exception.handler.GlobalExceptionHandler;
import com.joshsoftware.templateDrivenDocumentService.util.filter.RequestIdFilter;
import com.joshsoftware.templateDrivenDocumentService.service.DocumentGenerationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Runs the controller with the real RequestIdFilter and GlobalExceptionHandler.
@WebMvcTest(GenerateDocumentController.class)
@Import({GlobalExceptionHandler.class, RequestIdFilter.class})
class GenerateDocumentControllerTest {

    // The service is covered by DocumentGenerationServiceImplTest; here it only needs to exist.
    @MockitoBean
    private DocumentGenerationService documentGenerationService;

    private static final String URL = "/api/v1/generate-document";
    private static final String VALID_BODY = """
            {"templateId":"123dbjhbfjh","channel":"MOBILE","version":1,
             "payload":{"userId":"2026","templateId":"generate-document"}}""";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void validRequestReturnsApiResponse() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .header(HeaderConstants.X_REQUEST_ID, "req-1")
                        .content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(header().string(HeaderConstants.X_REQUEST_ID, "req-1"))
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.message").value("Document generated"));
    }

    @Test
    void missingFieldsGiveInvalidRequestWithViolations() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .header(HeaderConstants.X_REQUEST_ID, "req-2")
                        .content("{\"templateId\":\"Bad Id!\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.requestId").value("req-2"))
                .andExpect(jsonPath("$.violations.length()").value(4))
                .andExpect(jsonPath("$.violations[?(@.field=='channel')].rule").value("NotNull"))
                .andExpect(jsonPath("$.violations[?(@.field=='version')].rule").value("NotNull"))
                .andExpect(jsonPath("$.violations[?(@.field=='payload')].rule").value("NonEmptyJsonObject"))
                .andExpect(jsonPath("$.violations[?(@.field=='templateId')].rule").value("Pattern"));
    }

    @Test
    void malformedJsonGivesInvalidRequest() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.requestId").exists());
    }

    @Test
    void nonObjectPayloadGivesInvalidRequest() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"templateId\":\"123dbjhbfjh\",\"channel\":\"MOBILE\",\"version\":1,\"payload\":\"text\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));
    }

    @Test
    void emptyPayloadGivesInvalidRequest() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"templateId\":\"123dbjhbfjh\",\"channel\":\"MOBILE\",\"version\":1,\"payload\":{}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.violations[0].field").value("payload"))
                .andExpect(jsonPath("$.violations[0].rule").value("NonEmptyJsonObject"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"text\"", "123", "[]", "[{\"a\":1}]", "null"})
    void nonObjectPayloadGivesPayloadViolation(String payload) throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"templateId\":\"123dbjhbfjh\",\"channel\":\"MOBILE\",\"version\":1,\"payload\":" + payload + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.violations[0].field").value("payload"))
                .andExpect(jsonPath("$.violations[0].rule").value("NonEmptyJsonObject"));
    }

    // Amounts must reach the engine exactly as sent: no Double rounding, no lost scale.
    @Test
    void payloadDecimalsKeepExactValueAndScale() {
        GenerateDocumentRequestDTO request = objectMapper.readValue("""
                {"templateId":"abc","channel":"MOBILE","version":1,
                 "payload":{"amount":14400.10,"big":12345678901234567890.123456789}}""",
                GenerateDocumentRequestDTO.class);

        JsonNode amount = request.getPayload().get("amount");
        assertThat(amount.isBigDecimal()).isTrue();
        assertThat(amount.decimalValue()).isEqualTo(new BigDecimal("14400.10"));
        assertThat(request.getPayload().get("big").decimalValue())
                .isEqualTo(new BigDecimal("12345678901234567890.123456789"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"MOBILE", "NET_BANKING", "WHATSAPP"})
    void supportedChannelsAreAccepted(String channel) throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"templateId\":\"123dbjhbfjh\",\"channel\":\"" + channel + "\",\"version\":1,\"payload\":{\"a\":1}}"))
                .andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"FAX", "API", "mobile", ""})
    void unsupportedChannelGivesInvalidRequest(String channel) throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"templateId\":\"123dbjhbfjh\",\"channel\":\"" + channel + "\",\"version\":1,\"payload\":{\"a\":1}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc-123", "abc_123", "abc 123", "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"})
    void invalidTemplateIdGivesInvalidRequest(String templateId) throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"templateId\":\"" + templateId + "\",\"channel\":\"MOBILE\",\"version\":1,\"payload\":{\"a\":1}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.violations[0].field").value("templateId"))
                .andExpect(jsonPath("$.violations[0].rule").value("Pattern"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "null"})
    void missingOrNonPositiveVersionGivesInvalidRequest(String version) throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"templateId\":\"statement\",\"channel\":\"MOBILE\",\"version\":" + version
                                + ",\"payload\":{\"a\":1}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.violations[0].field").value("version"));
    }

    @Test
    void wrongContentTypeGives415() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.errorCode").value("UNSUPPORTED_MEDIA_TYPE"));
    }

    @Test
    void wrongMethodGives405() throws Exception {
        mockMvc.perform(get(URL))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.errorCode").value("METHOD_NOT_ALLOWED"));
    }

    @Test
    void invalidRequestIdHeaderGoesThroughGlobalHandler() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .header(HeaderConstants.X_REQUEST_ID, "bad id;")
                        .content(VALID_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.requestId").exists());
    }
}
