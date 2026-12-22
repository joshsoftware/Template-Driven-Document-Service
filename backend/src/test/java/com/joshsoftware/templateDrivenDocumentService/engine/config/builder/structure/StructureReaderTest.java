package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.structure;

import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.UploadException;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.UploadViolationRule;
import com.joshsoftware.templateDrivenDocumentService.support.Fixtures;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class StructureReaderTest {

    // The statement template's fields, in file order, containers included
    @Test
    void readsTheStatementTemplateFields() {
        Map<String, StructureField> fields = byPath(read("template-fields.json", UploadSource.TEMPLATE_FIELDS));

        assertThat(fields.keySet()).startsWith("customerName", "address", "address.lines", "address.city")
                .contains("transactions", "transactions[].amount", "transactions[].drCr", "closingBalance");
        assertThat(fields.get("address").fieldType()).isEqualTo(UploadFieldType.OBJECT);
        assertThat(fields.get("address.lines").fieldType()).isEqualTo(UploadFieldType.VALUE_ARRAY);
        assertThat(fields.get("transactions").fieldType()).isEqualTo(UploadFieldType.OBJECT_ARRAY);
        assertThat(fields.get("transactions[].amount").fieldType()).isEqualTo(UploadFieldType.VALUE);
        assertThat(fields.values()).allSatisfy(field -> assertThat(field.sample()).isNull());
    }

    // The bank sample gives its own paths, each with the first value seen
    @Test
    void readsTheStatementSampleWithValues() {
        Map<String, StructureField> fields = byPath(read("samples/payload-complete.json", UploadSource.SAMPLE_PAYLOAD));

        assertThat(fields.get("AccountStatement[].TransactionAmount").sample().asString()).isEqualTo("14400");
        assertThat(fields.get("CustomerDetails.AddressDetails[].City").sample().asString()).isEqualTo("TEST CITY");
        assertThat(fields.get("CustomerDetails.AddressDetails[].AddressLine").fieldType())
                .isEqualTo(UploadFieldType.VALUE_ARRAY);
        assertThat(fields.get("AccountStatement[].BalanceInfo").fieldType()).isEqualTo(UploadFieldType.OBJECT_ARRAY);
        assertThat(fields.get("AccountStatement[].BalanceInfo[].Currency").sample().intValue()).isEqualTo(1);
    }

    // Bank array items can differ, so every key any item has is listed, and a later item fills a missing value
    @Test
    void mergesKeysAcrossSampleItems() {
        Map<String, StructureField> fields = byPath(StructureReader.readFields("""
                { "Txns": [ { "Amt": null }, { "Amt": "10", "Ref": "R1" } ] }
                """, UploadSource.SAMPLE_PAYLOAD));

        assertThat(fields.keySet()).containsExactly("Txns", "Txns[].Amt", "Txns[].Ref");
        assertThat(fields.get("Txns[].Amt").sample().asString()).isEqualTo("10");
    }

    // Case 4 of the design: arrays of objects inside arrays of objects (R8)
    @Test
    void readsNestedArraysOfObjects() {
        List<StructureField> fields = StructureReader.readFields("""
                { "transactions": [ { "amount": "", "charges": [ { "type": "", "amount": "" } ] } ] }
                """, UploadSource.TEMPLATE_FIELDS);

        assertThat(fields).extracting(StructureField::path).containsExactly(
                "transactions", "transactions[].amount", "transactions[].charges",
                "transactions[].charges[].type", "transactions[].charges[].amount");
    }

    @Test
    void allowsFiveLevelsOfKeys() {
        List<StructureField> fields = StructureReader.readFields("""
                { "a": { "b": { "c": { "d": { "e": "" } } } } }
                """, UploadSource.TEMPLATE_FIELDS);

        assertThat(fields).extracting(StructureField::path).contains("a.b.c.d.e");
    }

    // A broken template fields file names the key and the rule it breaks
    @ParameterizedTest
    @MethodSource("brokenTemplateFields")
    void rejectsBrokenTemplateFields(String json, UploadViolationRule rule, String field, String message) {
        assertThatThrownBy(() -> StructureReader.readFields(json, UploadSource.TEMPLATE_FIELDS))
                .isInstanceOfSatisfying(UploadException.class, e -> {
                    assertThat(e.getRule()).isEqualTo(rule);
                    assertThat(e.getField()).isEqualTo(field);
                    assertThat(e.getMessage()).isEqualTo(message);
                });
    }

    static Stream<Arguments> brokenTemplateFields() {
        return Stream.of(
                arguments("  ", UploadViolationRule.EMPTY, null, "The file is empty"),
                arguments("{ \"a\": ", UploadViolationRule.NOT_JSON, null, "The file is not valid JSON"),
                arguments("{ \"a\": \"\" } {}", UploadViolationRule.NOT_JSON, null, "The file is not valid JSON"),
                arguments("[ { \"a\": \"\" } ]", UploadViolationRule.ROOT_NOT_OBJECT, null,
                        "The file must be a JSON object"),
                arguments("{ }", UploadViolationRule.NO_FIELDS, null, "The file has no fields"),
                arguments("{ \"customer.name\": \"\" }", UploadViolationRule.KEY_HAS_DOT, "customer.name",
                        "Key customer.name can't contain a dot"),
                arguments("{ \"address\": { \"pin.code\": \"\" } }", UploadViolationRule.KEY_HAS_DOT,
                        "address.pin.code", "Key pin.code in address can't contain a dot"),
                arguments("{ \"txn[]\": \"\" }", UploadViolationRule.KEY_HAS_BRACKET, "txn[]",
                        "Key txn[] can't contain [ or ]"),
                arguments("{ \"customer_name\": \"\" }", UploadViolationRule.KEY_NOT_CAMEL_CASE, "customer_name",
                        "Key customer_name must be camelCase: letters and digits, starting with a lowercase letter"),
                arguments("{ \"CustomerName\": \"\" }", UploadViolationRule.KEY_NOT_CAMEL_CASE, "CustomerName",
                        "Key CustomerName must be camelCase: letters and digits, starting with a lowercase letter"),
                arguments("{ \"transactions\": [ { \"amount\": \"\" }, { \"amount\": \"\" } ] }",
                        UploadViolationRule.ARRAY_MANY_OBJECTS, "transactions",
                        "Array transactions must hold one object listing all its keys"),
                arguments("{ \"address\": { \"lines\": [\"12 TEST ROAD\"] } }",
                        UploadViolationRule.ARRAY_OF_VALUES_NOT_EMPTY, "address.lines",
                        "Array address.lines of plain values must be []"),
                arguments("{ \"address\": {} }", UploadViolationRule.EMPTY_OBJECT, "address",
                        "Object address is empty"),
                arguments("{ \"transactions\": [ {} ] }", UploadViolationRule.EMPTY_OBJECT, "transactions[]",
                        "Object transactions[] is empty"),
                arguments("{ \"address\": { \"city\": \"\", \"city\": \"\" } }", UploadViolationRule.DUPLICATE_KEY,
                        "address.city", "Key address.city appears twice"),
                arguments("{ \"a\": { \"b\": { \"c\": { \"d\": { \"e\": { \"f\": \"\" } } } } } }",
                        UploadViolationRule.TOO_DEEP, "a.b.c.d.e.f", "Key a.b.c.d.e.f is nested deeper than 5 levels"));
    }

    // Bank keys are free-form, but a payload path cannot address a dot, bracket or space
    @ParameterizedTest
    @MethodSource("brokenSamples")
    void rejectsBrokenSamples(String json, UploadViolationRule rule, String message) {
        assertThatThrownBy(() -> StructureReader.readFields(json, UploadSource.SAMPLE_PAYLOAD))
                .isInstanceOfSatisfying(UploadException.class, e -> {
                    assertThat(e.getRule()).isEqualTo(rule);
                    assertThat(e.getMessage()).isEqualTo(message);
                });
    }

    static Stream<Arguments> brokenSamples() {
        return Stream.of(
                arguments("[]", UploadViolationRule.ROOT_NOT_OBJECT, "The file must be a JSON object"),
                arguments("{ \"Customer Name\": \"X\" }", UploadViolationRule.KEY_NOT_ADDRESSABLE,
                        "Key Customer Name can't contain a dot, [ ] or spaces"),
                arguments("{ \"Txns\": [ { \"Amt\": \"1\", \"Amt\": \"2\" } ] }", UploadViolationRule.DUPLICATE_KEY,
                        "Key Txns[].Amt appears twice"));
    }

    // Naming rules are for template fields only: bank keys such as CodeDRCR or Account_No are fine
    @Test
    void appliesNoNamingRulesToTheSample() {
        List<StructureField> fields = StructureReader.readFields("""
                { "Account_No": "1", "Lines": ["a", "b"], "Txns": [ { "CodeDRCR": "C" }, { "CodeDRCR": "D" } ] }
                """, UploadSource.SAMPLE_PAYLOAD);

        assertThat(fields).extracting(StructureField::path)
                .containsExactly("Account_No", "Lines", "Txns", "Txns[].CodeDRCR");
    }

    private static List<StructureField> read(String fixture, UploadSource source) {
        return StructureReader.readFields(Fixtures.text(fixture), source);
    }

    private static Map<String, StructureField> byPath(List<StructureField> fields) {
        return fields.stream().collect(Collectors.toMap(StructureField::path, Function.identity(),
                (a, b) -> a, java.util.LinkedHashMap::new));
    }
}
