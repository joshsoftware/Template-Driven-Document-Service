package com.joshsoftware.templateDrivenDocumentService.engine.config.check;

import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// One problem found in a template version. location is an element path for HTML
// ("/html/body/div[2]/img@src") and a field path for mapping and contract ("transactions.amount").
public record CheckIssue(Severity severity, Step step, String location, Rule rule, String message) {

    // "mapping field 'a.b': bad path" -> "a.b"
    private static final Pattern FIELD = Pattern.compile("field '([^']*)'");

    public CheckIssue {
        Objects.requireNonNull(severity, "severity");
        Objects.requireNonNull(step, "step");
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(rule, "rule");
        Objects.requireNonNull(message, "message");
    }

    public static CheckIssue of(Rule rule, String location, String message) {
        return new CheckIssue(rule.severity(), rule.step(), location, rule, message);
    }

    // Engine load errors name the field in their message; use it as the location when there is one
    static CheckIssue fromLoadError(Rule rule, String fallbackLocation, String message) {
        Matcher m = FIELD.matcher(message);
        return of(rule, m.find() ? m.group(1) : fallbackLocation, message);
    }

    public boolean isError() {
        return severity == Severity.ERROR;
    }
}
