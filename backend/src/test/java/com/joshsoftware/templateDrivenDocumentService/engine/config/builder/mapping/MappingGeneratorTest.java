package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping;

import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.DocumentDefinitionParser;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.MappingGenerationViolationRule;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.MappingGenerationException;
import com.joshsoftware.templateDrivenDocumentService.support.Fixtures;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class MappingGeneratorTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final DocumentDefinitionParser PARSER = new DocumentDefinitionParser(JSON);
    private static final Map<String, String> DATE_FORMATS =
            Map.of("date", "yyyyMMdd", "datetime", "yyyy-MM-dd'T'HH:mm:ss");

    // Acceptance: the statement pairs give the hand-written mapping.json
    @Test
    void statementPairsGenerateTheHandWrittenMapping() {
        RawMapping raw = JSON.readValue(Fixtures.text("raw-mapping.json"), RawMapping.class);

        JsonNode mapping = MappingGenerator.generate(raw);

        assertThat(mapping).isEqualTo(Fixtures.json("mapping.json"));
        assertLoads(mapping);
    }

    @Test
    void ruleASingleFieldIsAPlainPath() {
        JsonNode transform = generate(Map.of("customerName", "CustomerDetails.CustomerName"), Map.of());

        assertThat(transform).isEqualTo(json("""
                { "customerName": "CustomerDetails.CustomerName" }"""));
    }

    @Test
    void ruleBKeywordsBecomeSystemCallsOrNull() {
        JsonNode transform = generate(fields(
                "statementDate", "TODAY",
                "generatedAt", "NOW",
                "remarks", "EMPTY"), Map.of());

        assertThat(transform).isEqualTo(json("""
                { "statementDate": "system.today()", "generatedAt": "system.now()", "remarks": null }"""));
    }

    @Test
    void ruleCLoopReadsTheBankArray() {
        JsonNode transform = generate(fields(
                "transactions[].amount", "Statement.Txns[].Amt",
                "transactions[].drCr", "Statement.Txns[].CodeDRCR"), Map.of());

        assertThat(transform).isEqualTo(json("""
                { "transactions": { "from": "Statement.Txns", "map": { "amount": "Amt", "drCr": "CodeDRCR" } } }"""));
    }

    @Test
    void ruleDPickOneUsesTheFilter() {
        JsonNode transform = generate(fields(
                "address.lines", "CustomerDetails.AddressDetails[].AddressLine",
                "address.city", "CustomerDetails.AddressDetails[].City"),
                Map.of("address", Map.of("AddressType", "Resedential Address")));

        assertThat(transform).isEqualTo(json("""
                { "address": {
                    "from": "CustomerDetails.AddressDetails",
                    "select": { "AddressType": "Resedential Address" },
                    "map": { "lines": "AddressLine", "city": "City" } } }"""));
    }

    // Fields of one bank object, even a nested one, share the closest common parent
    @Test
    void ruleEOneObjectUsesAnEmptySelect() {
        JsonNode transform = generate(fields(
                "branch.name", "AccountDetails.BranchName",
                "branch.ifsc", "AccountDetails.Codes.IFSC"), Map.of());

        assertThat(transform).isEqualTo(json("""
                { "branch": { "from": "AccountDetails", "select": {}, "map": { "name": "BranchName", "ifsc": "Codes.IFSC" } } }"""));
    }

    // Case 4 in the design: the 1st [] pairs with the 1st [], the 2nd with the 2nd
    @Test
    void loopNestedTwoLevelsRecurses() {
        JsonNode transform = generate(fields(
                "transactions[].amount", "AccountStatement[].TransactionAmount",
                "transactions[].charges[].type", "AccountStatement[].Charges[].ChargeType",
                "transactions[].charges[].amount", "AccountStatement[].Charges[].ChargeAmt"), Map.of());

        assertThat(transform).isEqualTo(json("""
                { "transactions": {
                    "from": "AccountStatement",
                    "map": {
                      "amount": "TransactionAmount",
                      "charges": { "from": "Charges", "map": { "type": "ChargeType", "amount": "ChargeAmt" } } } } }"""));
    }

    @Test
    void threeAddressTypesBecomeThreePickOnes() {
        Map<String, String> fields = new LinkedHashMap<>();
        Map<String, Map<String, String>> filters = new LinkedHashMap<>();
        for (String type : new String[]{"residential", "permanent", "office"}) {
            fields.put(type + "Address.city", "CustomerDetails.AddressDetails[].City");
            fields.put(type + "Address.pinCode", "CustomerDetails.AddressDetails[].PinCode");
            filters.put(type + "Address", Map.of("AddressType", type));
        }

        JsonNode transform = generate(fields, filters);

        for (String type : new String[]{"residential", "permanent", "office"}) {
            assertThat(transform.get(type + "Address")).isEqualTo(json("""
                    { "from": "CustomerDetails.AddressDetails",
                      "select": { "AddressType": "%s" },
                      "map": { "city": "City", "pinCode": "PinCode" } }""".formatted(type)));
        }
    }

    // A filter keyed by its full template path picks one item inside each loop item
    @Test
    void pickOneInsideALoop() {
        JsonNode transform = generate(fields(
                "transactions[].amount", "AccountStatement[].Amt",
                "transactions[].beneficiary.name", "AccountStatement[].Parties[].Name"),
                Map.of("transactions[].beneficiary", Map.of("Role", "BENEFICIARY")));

        assertThat(transform).isEqualTo(json("""
                { "transactions": {
                    "from": "AccountStatement",
                    "map": {
                      "amount": "Amt",
                      "beneficiary": { "from": "Parties", "select": { "Role": "BENEFICIARY" }, "map": { "name": "Name" } } } } }"""));
    }

    @Test
    void objectHoldingALoopKeepsTheLoopInside() {
        JsonNode transform = generate(fields(
                "account.number", "AccountDetails.AccountId",
                "account.transactions[].amount", "AccountDetails.Txns[].Amt"), Map.of());

        assertThat(transform).isEqualTo(json("""
                { "account": {
                    "from": "AccountDetails",
                    "select": {},
                    "map": { "number": "AccountId", "transactions": { "from": "Txns", "map": { "amount": "Amt" } } } } }"""));
    }

    // V5: an array of plain values is copied as it is
    @Test
    void arrayOfValuesInALoopIsAPlainPath() {
        JsonNode transform = generate(fields(
                "transactions[].tags", "AccountStatement[].Tags",
                "transactions[].postedOn", "TODAY"), Map.of());

        assertThat(transform).isEqualTo(json("""
                { "transactions": { "from": "AccountStatement", "map": { "tags": "Tags", "postedOn": "system.today()" } } }"""));
    }

    @Test
    void dateFormatsAreLeftOutWhenNoneGiven() {
        JsonNode mapping = MappingGenerator.generate(new RawMapping(null, null, Map.of("name", "Customer.Name")));

        assertThat(mapping.has("dateFormats")).isFalse();
        assertLoads(mapping);
    }

    // The engine can't print TODAY or NOW without its pattern, so the generator asks for it, even inside a loop
    @ParameterizedTest
    @MethodSource("keywordsWithoutTheirDateFormat")
    void refusesKeywordWithoutItsDateFormat(Map<String, String> dateFormats, Map<String, String> fields,
                                            String field, String message) {
        assertThatThrownBy(() -> MappingGenerator.generate(new RawMapping(dateFormats, null, fields)))
                .isInstanceOfSatisfying(MappingGenerationException.class, e -> {
                    assertThat(e.getRule()).isEqualTo(MappingGenerationViolationRule.MISSING_DATE_FORMAT);
                    assertThat(e.getField()).isEqualTo(field);
                    assertThat(e.getMessage()).isEqualTo(message);
                });
    }

    static Stream<Arguments> keywordsWithoutTheirDateFormat() {
        return Stream.of(
                arguments(null, Map.of("statementDate", "TODAY"),
                        "statementDate", "statementDate uses TODAY; add dateFormats.date"),
                arguments(Map.of("date", "yyyyMMdd"), fields("statementDate", "TODAY", "generatedAt", "NOW"),
                        "generatedAt", "generatedAt uses NOW; add dateFormats.datetime"),
                arguments(Map.of("datetime", "yyyy-MM-dd'T'HH:mm:ss"),
                        fields("transactions[].amount", "Txns[].Amt", "transactions[].postedOn", "TODAY"),
                        "transactions[].postedOn", "transactions[].postedOn uses TODAY; add dateFormats.date"));
    }

    // EMPTY needs no pattern
    @Test
    void emptyNeedsNoDateFormat() {
        JsonNode mapping = MappingGenerator.generate(new RawMapping(null, null, Map.of("remarks", "EMPTY")));

        assertThat(mapping.get("transform").get("remarks").isNull()).isTrue();
        assertLoads(mapping);
    }

    @ParameterizedTest
    @MethodSource("unsupportedPairs")
    void refusesPairsMappingJsonCannotExpress(Map<String, String> fields, Map<String, Map<String, String>> filters,
                                               MappingGenerationViolationRule rule, String field, String message) {
        assertThatThrownBy(() -> MappingGenerator.generate(new RawMapping(DATE_FORMATS, filters, fields)))
                .isInstanceOfSatisfying(MappingGenerationException.class, e -> {
                    assertThat(e.getRule()).isEqualTo(rule);
                    assertThat(e.getField()).isEqualTo(field);
                    assertThat(e.getMessage()).isEqualTo(message);
                });
    }

    static Stream<Arguments> unsupportedPairs() {
        return Stream.of(
                arguments(Map.of(), Map.of(), MappingGenerationViolationRule.NO_FIELDS, null, "No field is mapped"),
                arguments(Map.of("address..city", "A.City"), Map.of(), MappingGenerationViolationRule.BAD_TEMPLATE_PATH,
                        "address..city", "Template path address..city is not a field path"),
                arguments(Map.of("city", "A City"), Map.of(), MappingGenerationViolationRule.BAD_BANK_PATH,
                        "city", "Bank path for city is not a payload path"),
                arguments(fields("address", "A.Address", "address.city", "A.City"), Map.of(),
                        MappingGenerationViolationRule.TEMPLATE_PATH_CONFLICT, "address",
                        "Template path address is used both as a value and as an object or list"),
                arguments(Map.of("amount", "Txns[].Amt"), Map.of(), MappingGenerationViolationRule.LIST_COUNT_MISMATCH,
                        "amount", "Template path amount and its bank path have a different number of lists"),
                arguments(Map.of("transactions[].charges[].type", "Txns[].ChargeType"), Map.of(),
                        MappingGenerationViolationRule.LIST_COUNT_MISMATCH, "transactions[].charges[].type",
                        "Template path transactions[].charges[].type and its bank path have a different number of lists"),
                // V3b: a loop field from outside the loop's bank array
                arguments(fields("transactions[].amount", "Txns[].Amt", "transactions[].from", "Period.FromDate"),
                        Map.of(), MappingGenerationViolationRule.LOOP_FIELD_OUTSIDE_ARRAY, "transactions[].from",
                        "Field transactions[].from reads from outside the bank list of its loop; not supported in phase 1"),
                arguments(fields("transactions[].amount", "Txns[].Amt", "transactions[].fee", "Fees[].Amt"),
                        Map.of(), MappingGenerationViolationRule.LOOP_FIELD_OUTSIDE_ARRAY, "transactions[].fee",
                        "Field transactions[].fee reads from outside the bank list of its loop; not supported in phase 1"),
                // V4: one template object from two bank objects
                arguments(fields("address.city", "Customer.City", "address.branch", "Account.Branch"), Map.of(),
                        MappingGenerationViolationRule.MIXED_BANK_PARENTS, "address",
                        "Fields of address come from different bank objects; not supported in phase 1"),
                arguments(fields("address.city", "Home[].City", "address.pin", "Work[].Pin"),
                        Map.of("address", Map.of("Type", "HOME")),
                        MappingGenerationViolationRule.MIXED_BANK_PARENTS, "address",
                        "Fields of address come from different bank objects; not supported in phase 1"),
                arguments(Map.of("address.city", "Customer.Addresses[].City"), Map.of(),
                        MappingGenerationViolationRule.LIST_NEEDS_FILTER, "address",
                        "Object address reads from a bank list; add a filter to choose the item"),
                arguments(Map.of("address.city", "Customer.City"), Map.of("address", Map.of("Type", "HOME")),
                        MappingGenerationViolationRule.FILTER_ON_NON_LIST, "address",
                        "Filter on address needs its fields to come from a bank list"),
                arguments(Map.of("address.printedOn", "TODAY"), Map.of(), MappingGenerationViolationRule.NO_BANK_SOURCE,
                        "address", "address needs at least one field mapped to a bank path"),
                arguments(Map.of("city", "Customer.City"), Map.of("address", Map.of("Type", "HOME")),
                        MappingGenerationViolationRule.UNUSED_FILTER, "address",
                        "Filter address matches no template object"));
    }

    private static JsonNode generate(Map<String, String> fields, Map<String, Map<String, String>> filters) {
        JsonNode mapping = MappingGenerator.generate(new RawMapping(DATE_FORMATS, filters, fields));
        assertLoads(mapping);
        return mapping.get("transform");
    }

    // Every generated mapping must load in the engine's own reader
    private static void assertLoads(JsonNode mapping) {
        assertThat(PARSER.parseMapping(JSON.writeValueAsString(mapping)).rules()).isNotEmpty();
    }

    private static Map<String, String> fields(String... pathPairs) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (int i = 0; i < pathPairs.length; i += 2) {
            fields.put(pathPairs[i], pathPairs[i + 1]);
        }
        return fields;
    }

    private static JsonNode json(String text) {
        return JSON.readTree(text);
    }
}
