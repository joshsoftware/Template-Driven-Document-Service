package com.joshsoftware.templateDrivenDocumentService.service.admin.support;

import com.joshsoftware.templateDrivenDocumentService.dto.CheckIssueDTO;
import com.joshsoftware.templateDrivenDocumentService.engine.config.check.CheckIssue;
import com.joshsoftware.templateDrivenDocumentService.engine.config.check.Rule;
import com.joshsoftware.templateDrivenDocumentService.engine.config.check.Step;
import com.joshsoftware.templateDrivenDocumentService.engine.config.check.TemplateChecker;
import com.joshsoftware.templateDrivenDocumentService.entity.DraftTemplate;
import com.joshsoftware.templateDrivenDocumentService.enums.VerificationStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

// Works out a draft's three verification statuses from TemplateChecker (Template Admin LLD v2 §3):
//   HTML      PASS: set, and no HTML-step ERROR
//   mapping   PASS: set, and no INVALID_MAPPING
//   contract  PASS: set, the mapping passes, and no CONTRACT-step ERROR (cross-checks against the mapping included)
// A missing part is FAIL. WARNINGs never fail a part: they need a sample payload the server doesn't store.
@Component
@RequiredArgsConstructor
public class DraftVerifier {

    private final TemplateChecker checker;

    public DraftVerification verify(String templateHtml, String mappingJson, String contractJson) {
        List<CheckIssue> issues = checker.checkAll(templateHtml, mappingJson, contractJson);
        boolean html = isSet(templateHtml)
                && issues.stream().noneMatch(i -> i.isError() && i.step() == Step.HTML);
        boolean mapping = isSet(mappingJson)
                && issues.stream().noneMatch(i -> i.rule() == Rule.INVALID_MAPPING);
        boolean contract = isSet(contractJson) && mapping
                && issues.stream().noneMatch(i -> i.isError() && i.step() == Step.CONTRACT);
        return new DraftVerification(VerificationStatus.of(html), VerificationStatus.of(mapping),
                VerificationStatus.of(contract), issues.stream().map(CheckIssueDTO::from).toList());
    }

    public DraftVerification verify(DraftTemplate draft) {
        return verify(draft.getTemplateHtml(), draft.getMappingJson(), draft.getContractJson());
    }

    // What submit, approve and publish need: every part PASS and a description.
    // Returns the issues that block it (empty when the draft is ready).
    public static List<CheckIssueDTO> blockingIssues(DraftTemplate draft, DraftVerification verification) {
        List<CheckIssueDTO> blocking = new ArrayList<>(verification.issues().stream()
                .filter(CheckIssueDTO::isError).toList());
        if (!isSet(draft.getDescription())) {
            blocking.add(CheckIssueDTO.descriptionMissing());
        }
        if (blocking.isEmpty() && !verification.allPass()) {
            // A missing part with no issue of its own (should not happen, but never let it through)
            blocking.add(new CheckIssueDTO("ERROR", "DETAILS", "draft", "PART_MISSING", "every part must pass"));
        }
        return List.copyOf(blocking);
    }

    private static boolean isSet(String text) {
        return text != null && !text.isBlank();
    }
}
