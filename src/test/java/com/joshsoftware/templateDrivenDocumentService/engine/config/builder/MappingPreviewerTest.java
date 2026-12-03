package com.joshsoftware.templateDrivenDocumentService.engine.config.builder;

import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.DocumentDefinitionParser;
import com.joshsoftware.templateDrivenDocumentService.engine.config.check.CheckIssue;
import com.joshsoftware.templateDrivenDocumentService.engine.config.check.Rule;
import com.joshsoftware.templateDrivenDocumentService.engine.config.check.TemplateChecker;
import com.joshsoftware.templateDrivenDocumentService.support.Fixtures;
import com.joshsoftware.templateDrivenDocumentService.support.SampleCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class MappingPreviewerTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    // 2024-06-01 10:00 in India, the same clock the mapping engine tests use for the expected files
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2024-06-01T04:30:00Z"), ZoneId.of("Asia/Kolkata"));
    private static final DocumentDefinitionParser PARSER = new DocumentDefinitionParser(JSON);
    private static final MappingPreviewer PREVIEWER =
            new MappingPreviewer(PARSER, new TemplateChecker(PARSER, CLOCK), CLOCK);

    // No contract anywhere: the preview gives exactly what the generate path's transform gives
    @ParameterizedTest(name = "{0}")
    @MethodSource("mappingCases")
    void previewsTheStatementMappingWithoutAContract(SampleCase sample) {
        JsonNode payload = Fixtures.json(sample.payload());

        MappingPreview preview = PREVIEWER.preview(Fixtures.text("mapping.json"), payload);

        assertThat(preview.mapped()).isEqualTo(Fixtures.json(sample.expected()));
        assertThat(preview.issues()).noneMatch(CheckIssue::isError);
        assertThat(payload).isEqualTo(Fixtures.json(sample.payload()));
    }

    static Stream<SampleCase> mappingCases() {
        return SampleCase.forStage("mapping");
    }

    @Test
    void invalidMappingGivesNoOutputAndOneIssue() {
        MappingPreview preview = PREVIEWER.preview("{\"transform\":{\"a\":\"A..\"}}", JSON.readTree("{}"));

        assertThat(preview.mapped()).isNull();
        assertThat(preview.issues()).extracting(CheckIssue::rule).containsExactly(Rule.INVALID_MAPPING);
    }

    @Test
    void includesTemplateDataIssues() {
        MappingPreview preview = PREVIEWER.preview("{\"transform\":{\"a\":\"A\"}}",
                JSON.readTree("{\"A\":\"x\"}"), JSON.readTree("{\"a\":\"x\",\"b\":1}"));

        assertThat(preview.mapped()).isEqualTo(JSON.readTree("{\"a\":\"x\"}"));
        assertThat(preview.issues()).extracting(CheckIssue::rule).containsExactly(Rule.FIELD_NOT_MAPPED);
    }
}
