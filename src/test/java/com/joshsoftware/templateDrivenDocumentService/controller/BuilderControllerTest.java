package com.joshsoftware.templateDrivenDocumentService.controller;

import com.joshsoftware.templateDrivenDocumentService.config.BuilderConfig;
import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.DocumentDefinitionParser;
import com.joshsoftware.templateDrivenDocumentService.exception.handler.GlobalExceptionHandler;
import com.joshsoftware.templateDrivenDocumentService.service.impl.BuilderServiceImpl;
import com.joshsoftware.templateDrivenDocumentService.util.filter.RequestIdFilter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Real service and reader behind the endpoint; nothing touches the database
@WebMvcTest(BuilderController.class)
@Import({GlobalExceptionHandler.class, RequestIdFilter.class, BuilderServiceImpl.class, BuilderConfig.class,
        BuilderControllerTest.ParserConfig.class})
@TestPropertySource(properties = "tdds.builder.max-upload-size=1KB")
class BuilderControllerTest {

    // Only the parser from EngineConfig; the rest of it needs the database
    @TestConfiguration
    static class ParserConfig {
        @Bean
        DocumentDefinitionParser documentDefinitionParser(JsonMapper jsonMapper) {
            return new DocumentDefinitionParser(jsonMapper);
        }
    }

    private static final String PARSE_URL = "/api/v1/builder/parse";
    private static final String GENERATE_URL = "/api/v1/builder/generate";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Autowired
    private MockMvc mockMvc;

    @Test
    void templateFieldsGiveTheirPaths() throws Exception {
        String body = "{ \"customerName\": \"\", \"address\": { \"lines\": [], \"city\": \"\" },"
                + " \"transactions\": [ { \"amount\": \"\" } ] }";
        parse("TEMPLATE_FIELDS", body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fields[*].path").value(hasItems(
                        "customerName", "address.city", "address.lines", "transactions[].amount")))
                .andExpect(jsonPath("$.data.fields[2].path").value("address.lines"))
                .andExpect(jsonPath("$.data.fields[2].fieldType").value("VALUE_ARRAY"))
                .andExpect(jsonPath("$.data.fields[0].sampleValue").doesNotExist());
    }

    @Test
    void sampleGivesPathsWithValues() throws Exception {
        String body = "{ \"CustomerDetails\": { \"AddressDetails\": [ { \"City\": \"TEST CITY\" } ] } }";
        parse("SAMPLE_PAYLOAD", body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fields[2].path").value("CustomerDetails.AddressDetails[].City"))
                .andExpect(jsonPath("$.data.fields[2].fieldType").value("VALUE"))
                .andExpect(jsonPath("$.data.fields[2].sampleValue").value("TEST CITY"));
    }

    @Test
    void lowercaseSourceIsAccepted() throws Exception {
        parse("template_fields", "{ \"amount\": \"\" }")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fields[0].path").value("amount"));
    }

    @Test
    void brokenKeyGivesInvalidUploadNamingTheKey() throws Exception {
        parse("TEMPLATE_FIELDS", "{ \"customer.name\": \"\" }")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_UPLOAD"))
                .andExpect(jsonPath("$.message").value("Uploaded content is invalid"))
                .andExpect(jsonPath("$.violations[0].field").value("customer.name"))
                .andExpect(jsonPath("$.violations[0].rule").value("KEY_HAS_DOT"))
                .andExpect(jsonPath("$.violations[0].message").value("Key customer.name can't contain a dot"));
    }

    @Test
    void emptyBodyGivesEmpty() throws Exception {
        parse("TEMPLATE_FIELDS", "")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.violations[0].rule").value("EMPTY"))
                .andExpect(jsonPath("$.violations[0].field").doesNotExist());
    }

    @Test
    void bodyOverTheLimitGivesTooLarge() throws Exception {
        String body = "{ \"note\": \"" + "x".repeat(1100) + "\" }";
        parse("SAMPLE_PAYLOAD", body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_UPLOAD"))
                .andExpect(jsonPath("$.violations[0].rule").value("TOO_LARGE"))
                .andExpect(jsonPath("$.violations[0].message").value("The file is larger than 1 KB"));
    }

    @Test
    void missingSourceGivesInvalidRequest() throws Exception {
        mockMvc.perform(post(PARSE_URL).contentType(MediaType.APPLICATION_JSON).content("{ \"a\": \"\" }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.violations[0].field").value("source"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"other", "1"})
    void unknownSourceGivesInvalidRequest(String source) throws Exception {
        parse(source, "{ \"a\": \"\" }")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.violations[0].field").value("source"));
    }

    @Test
    void statementTemplateFieldsParse() throws Exception {
        parse("TEMPLATE_FIELDS", resource("/statement/v1/template-fields.json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fields[*].path").value(hasItems(
                        "transactions[].amount", "address.city", "address.lines")));
    }

    @Test
    void statementRawMappingGivesTheHandWrittenMapping() throws Exception {
        String response = generate(resource("/statement/v1/raw-mapping.json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Mapping generated"))
                .andReturn().getResponse().getContentAsString();

        assertThat(JSON.readTree(response).get("data").get("mapping"))
                .isEqualTo(JSON.readTree(resource("/statement/v1/mapping.json")));
    }

    @Test
    void keywordsBecomeSystemCallsOrNull() throws Exception {
        generate("{ \"dateFormats\": { \"date\": \"yyyyMMdd\", \"datetime\": \"yyyy-MM-dd'T'HH:mm:ss\" },"
                + " \"fields\": { \"name\": \"Customer.Name\", \"today\": \"TODAY\", \"now\": \"NOW\","
                + " \"blank\": \"EMPTY\" } }")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mapping.dateFormats.date").value("yyyyMMdd"))
                .andExpect(jsonPath("$.data.mapping.transform.name").value("Customer.Name"))
                .andExpect(jsonPath("$.data.mapping.transform.today").value("system.today()"))
                .andExpect(jsonPath("$.data.mapping.transform.now").value("system.now()"))
                .andExpect(jsonPath("$.data.mapping.transform.blank").value(nullValue()));
    }

    // Without its date format the engine would refuse TODAY; the designer gets a 400, not a 500
    @Test
    void keywordWithoutItsDateFormatGivesInvalidMapping() throws Exception {
        generate("{ \"fields\": { \"statementDate\": \"TODAY\" } }")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_MAPPING"))
                .andExpect(jsonPath("$.violations[0].field").value("statementDate"))
                .andExpect(jsonPath("$.violations[0].rule").value("MISSING_DATE_FORMAT"))
                .andExpect(jsonPath("$.violations[0].message").value("statementDate uses TODAY; add dateFormats.date"));
    }

    @Test
    void refusalGivesInvalidMappingNamingTheField() throws Exception {
        generate("{ \"fields\": { \"address.city\": \"Customer.Addresses[].City\" } }")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_MAPPING"))
                .andExpect(jsonPath("$.message").value("Field mapping cannot be turned into mapping.json"))
                .andExpect(jsonPath("$.violations[0].field").value("address"))
                .andExpect(jsonPath("$.violations[0].rule").value("LIST_NEEDS_FILTER"))
                .andExpect(jsonPath("$.violations[0].message")
                        .value("Object address reads from a bank list; add a filter to choose the item"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{ \"fields\": {} }"})
    void noFieldsGivesNoFields(String body) throws Exception {
        generate(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_MAPPING"))
                .andExpect(jsonPath("$.violations[0].rule").value("NO_FIELDS"))
                .andExpect(jsonPath("$.violations[0].field").doesNotExist());
    }

    // Duplicate key, unknown top-level key, a field value that is not text, no body
    @ParameterizedTest
    @ValueSource(strings = {
            "{ \"fields\": { \"a\": \"X.A\", \"a\": \"X.B\" } }",
            "{ \"fields\": { \"a\": \"X.A\" }, \"types\": {} }",
            "{ \"fields\": { \"a\": { \"b\": \"X.A\" } } }",
            ""})
    void malformedRequestGivesInvalidRequest(String body) throws Exception {
        generate(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));
    }

    private ResultActions generate(String body) throws Exception {
        return mockMvc.perform(post(GENERATE_URL).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions parse(String source, String body) throws Exception {
        return mockMvc.perform(post(PARSE_URL).param("source", source)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String resource(String path) throws IOException {
        try (InputStream in = BuilderControllerTest.class.getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
