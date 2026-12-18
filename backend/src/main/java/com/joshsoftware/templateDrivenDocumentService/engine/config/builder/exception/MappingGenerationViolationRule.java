package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception;

// Why pairs could not become mapping.json; each message names paths only, never values
public enum MappingGenerationViolationRule {

    NO_FIELDS("No field is mapped"),
    BAD_TEMPLATE_PATH("Template path %s is not a field path"),
    BAD_BANK_PATH("Bank path for %s is not a payload path"),
    TEMPLATE_PATH_CONFLICT("Template path %s is used both as a value and as an object or list"),
    LIST_COUNT_MISMATCH("Template path %s and its bank path have a different number of lists"),
    NO_BANK_SOURCE("%s needs at least one field mapped to a bank path"),
    // V3b
    LOOP_FIELD_OUTSIDE_ARRAY("Field %s reads from outside the bank list of its loop; not supported in phase 1"),
    // V4
    MIXED_BANK_PARENTS("Fields of %s come from different bank objects; not supported in phase 1"),
    LIST_NEEDS_FILTER("Object %s reads from a bank list; add a filter to choose the item"),
    FILTER_ON_NON_LIST("Filter on %s needs its fields to come from a bank list"),
    UNUSED_FILTER("Filter %s matches no template object"),
    MISSING_DATE_FORMAT("%s uses %s; add dateFormats.%s");

    private final String template;

    MappingGenerationViolationRule(String template) {
        this.template = template;
    }

    public String message(Object... args) {
        return template.formatted(args);
    }
}
