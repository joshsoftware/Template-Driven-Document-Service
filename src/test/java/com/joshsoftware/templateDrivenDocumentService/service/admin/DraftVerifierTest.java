package com.joshsoftware.templateDrivenDocumentService.service.admin;

import com.joshsoftware.templateDrivenDocumentService.dto.CheckIssueDTO;
import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.DocumentDefinitionParser;
import com.joshsoftware.templateDrivenDocumentService.engine.config.check.TemplateChecker;
import com.joshsoftware.templateDrivenDocumentService.entity.DraftTemplate;
import com.joshsoftware.templateDrivenDocumentService.enums.VerificationStatus;
import com.joshsoftware.templateDrivenDocumentService.service.admin.support.DraftVerification;
import com.joshsoftware.templateDrivenDocumentService.service.admin.support.DraftVerifier;
import com.joshsoftware.templateDrivenDocumentService.support.Fixtures;
import com.joshsoftware.templateDrivenDocumentService.support.TestTemplateInliner;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static com.joshsoftware.templateDrivenDocumentService.enums.VerificationStatus.FAIL;
import static com.joshsoftware.templateDrivenDocumentService.enums.VerificationStatus.PASS;
import static org.assertj.core.api.Assertions.assertThat;

// Template Admin LLD v2 §3: how the three verification statuses follow from TemplateChecker
class DraftVerifierTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2024-06-01T04:30:00Z"), ZoneId.of("Asia/Kolkata"));
    private static final DraftVerifier VERIFIER = new DraftVerifier(
            new TemplateChecker(new DocumentDefinitionParser(JsonMapper.builder().build()), CLOCK));

    private static final String HTML = TestTemplateInliner.inlinedStatementTemplate();
    private static final String MAPPING = Fixtures.text("mapping.json");
    private static final String CONTRACT = Fixtures.text("contract.json");

    @Test
    void completeStatementPassesEveryPart() {
        DraftVerification v = VERIFIER.verify(HTML, MAPPING, CONTRACT);

        assertStatuses(v, PASS, PASS, PASS);
        assertThat(v.allPass()).isTrue();
        assertThat(v.issues()).noneMatch(CheckIssueDTO::isError);
    }

    @Test
    void unsafeHtmlFailsOnlyTheHtmlPart() {
        DraftVerification v = VERIFIER.verify("<html><body><script>x()</script></body></html>", MAPPING, CONTRACT);

        assertStatuses(v, FAIL, PASS, PASS);
        assertThat(v.issues()).extracting(CheckIssueDTO::rule).contains("SCRIPT");
    }

    @Test
    void missingPartsFail() {
        assertStatuses(VERIFIER.verify(null, MAPPING, CONTRACT), FAIL, PASS, PASS);
        assertStatuses(VERIFIER.verify(HTML, MAPPING, null), PASS, PASS, FAIL);
        assertStatuses(VERIFIER.verify(HTML, null, CONTRACT), PASS, FAIL, FAIL);
    }

    // The contract status depends on the mapping: a broken mapping fails both
    @Test
    void brokenMappingAlsoFailsTheContract() {
        DraftVerification v = VERIFIER.verify(HTML, "{\"transform\":{\"a\":\"A..\"}}", CONTRACT);

        assertStatuses(v, PASS, FAIL, FAIL);
        assertThat(v.issues()).extracting(CheckIssueDTO::rule).contains("INVALID_MAPPING");
    }

    // A mapping that no longer fills the contract leaves the mapping PASS and turns the contract FAIL
    @Test
    void mappingThatBreaksTheContractFailsOnlyTheContract() {
        DraftVerification v = VERIFIER.verify(HTML, "{\"transform\":{\"onlyField\":\"x\"}}", CONTRACT);

        assertStatuses(v, PASS, PASS, FAIL);
    }

    @Test
    void blockingIssuesIncludeAMissingDescription() {
        DraftTemplate draft = new DraftTemplate();
        draft.setTemplateHtml(HTML);
        draft.setMappingJson(MAPPING);
        draft.setContractJson(CONTRACT);

        assertThat(DraftVerifier.blockingIssues(draft, VERIFIER.verify(draft)))
                .extracting(CheckIssueDTO::rule).containsExactly(CheckIssueDTO.DESCRIPTION_MISSING);

        draft.setDescription("Statement");
        assertThat(DraftVerifier.blockingIssues(draft, VERIFIER.verify(draft))).isEmpty();
    }

    private static void assertStatuses(DraftVerification v, VerificationStatus html, VerificationStatus mapping,
                                       VerificationStatus contract) {
        assertThat(v.templateHtml()).as("html").isEqualTo(html);
        assertThat(v.mapping()).as("mapping").isEqualTo(mapping);
        assertThat(v.contract()).as("contract").isEqualTo(contract);
    }
}
