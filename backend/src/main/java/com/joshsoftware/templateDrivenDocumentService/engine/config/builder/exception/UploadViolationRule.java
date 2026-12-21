package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception;

// Why an upload was refused; each message names a key or path, never a value
public enum UploadViolationRule {

    EMPTY("The file is empty"),
    NOT_JSON("The file is not valid JSON"),
    TOO_LARGE("The file is larger than %s"),
    TOO_DEEP("Key %s is nested deeper than %d levels"),
    DUPLICATE_KEY("Key %s appears twice"),
    // R1
    ROOT_NOT_OBJECT("The file must be a JSON object"),
    // R2
    KEY_HAS_DOT("Key %s can't contain a dot"),
    KEY_HAS_BRACKET("Key %s can't contain [ or ]"),
    KEY_NOT_CAMEL_CASE("Key %s must be camelCase: letters and digits, starting with a lowercase letter"),
    // R5
    ARRAY_MANY_OBJECTS("Array %s must hold one object listing all its keys"),
    // R6
    ARRAY_OF_VALUES_NOT_EMPTY("Array %s of plain values must be []"),
    // R7
    EMPTY_OBJECT("Object %s is empty"),
    NO_FIELDS("The file has no fields"),
    // Sample keys a payload path cannot address
    KEY_NOT_ADDRESSABLE("Key %s can't contain a dot, [ ] or spaces");

    private final String template;

    UploadViolationRule(String template) {
        this.template = template;
    }

    public String message(Object... args) {
        return template.formatted(args);
    }
}
