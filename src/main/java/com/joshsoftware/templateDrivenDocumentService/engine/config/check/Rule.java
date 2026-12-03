package com.joshsoftware.templateDrivenDocumentService.engine.config.check;

import static com.joshsoftware.templateDrivenDocumentService.engine.config.check.Severity.ERROR;
import static com.joshsoftware.templateDrivenDocumentService.engine.config.check.Severity.WARNING;

// Every check the builder runs (Template Admin LLD §5.1); each rule always has the same step and severity
public enum Rule {

    NOT_WELL_FORMED(Step.HTML, ERROR),
    SCRIPT(Step.HTML, ERROR),
    UNESCAPED_OUTPUT(Step.HTML, ERROR),
    TEMPLATE_INCLUDE(Step.HTML, ERROR),
    UNSAFE_EXPRESSION(Step.HTML, ERROR),
    EXTERNAL_URL(Step.HTML, ERROR),
    UNSAFE_DATA_URI(Step.HTML, ERROR),

    INVALID_MAPPING(Step.MAPPING, ERROR),
    PATH_NOT_IN_PAYLOAD(Step.MAPPING, WARNING),
    FIELD_NOT_MAPPED(Step.MAPPING, WARNING),
    SHAPE_MISMATCH(Step.MAPPING, WARNING),

    INVALID_CONTRACT(Step.CONTRACT, ERROR),
    MAPPING_NOT_IN_CONTRACT(Step.CONTRACT, ERROR),
    REQUIRED_NOT_MAPPED(Step.CONTRACT, ERROR),
    CONTRACT_SHAPE_MISMATCH(Step.CONTRACT, ERROR),
    CONTRACT_MISSING(Step.CONTRACT, ERROR),
    // The three parts together, as the generate path loads them; shown on the last step
    DEFINITION_INVALID(Step.CONTRACT, ERROR);

    private final Step step;
    private final Severity severity;

    Rule(Step step, Severity severity) {
        this.step = step;
        this.severity = severity;
    }

    public Step step() {
        return step;
    }

    public Severity severity() {
        return severity;
    }
}
