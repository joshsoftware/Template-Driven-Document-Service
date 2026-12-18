package com.joshsoftware.templateDrivenDocumentService.dto;

import com.joshsoftware.templateDrivenDocumentService.engine.config.check.CheckIssue;

// One problem found in a template's HTML, mapping or contract, or a missing detail.
// rule is a TemplateChecker rule name, or DESCRIPTION_MISSING for a draft without a description.
public record CheckIssueDTO(String severity, String step, String location, String rule, String message) {

    public static final String DESCRIPTION_MISSING = "DESCRIPTION_MISSING";

    public static CheckIssueDTO from(CheckIssue issue) {
        return new CheckIssueDTO(issue.severity().name(), issue.step().name(), issue.location(),
                issue.rule().name(), issue.message());
    }

    public static CheckIssueDTO descriptionMissing() {
        return new CheckIssueDTO("ERROR", "DETAILS", "description", DESCRIPTION_MISSING,
                "description is required to submit");
    }

    public boolean isError() {
        return "ERROR".equals(severity);
    }
}
