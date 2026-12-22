package com.joshsoftware.templateDrivenDocumentService.engine.config.check;

import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.DocumentDefinitionParser;
import com.joshsoftware.templateDrivenDocumentService.engine.common.exception.InvalidDefinitionException;
import com.joshsoftware.templateDrivenDocumentService.support.Fixtures;
import com.joshsoftware.templateDrivenDocumentService.support.TestTemplateInliner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.spy;

class TemplateCheckerTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2024-06-01T04:30:00Z"), ZoneId.of("Asia/Kolkata"));
    private static final TemplateChecker CHECKER = new TemplateChecker(new DocumentDefinitionParser(JSON), CLOCK);

    // Single quotes keep the table readable
    private static String json(String text) {
        return text.replace('\'', '"');
    }

    private static JsonNode node(String text) {
        return JSON.readTree(json(text));
    }

    // ---- the real statement config ----

    @Test
    void statementV1HasNoIssues() {
        List<CheckIssue> issues = CHECKER.checkAll(TestTemplateInliner.inlinedStatementTemplate(),
                Fixtures.text("mapping.json"), Fixtures.text("contract.json"));

        assertThat(issues).isEmpty();
    }

    @Test
    void statementMappingFitsItsPayloadAndTemplateData() {
        List<CheckIssue> issues = CHECKER.checkMapping(Fixtures.text("mapping.json"),
                Fixtures.json("samples/payload-complete.json"), Fixtures.json("samples/model.json"));

        assertThat(issues).isEmpty();
    }

    // ---- MAPPING step ----

    @ParameterizedTest(name = "{1}: {0}")
    @MethodSource("mappingCases")
    void reportsMappingRules(String scenario, Rule rule, String location, String mapping, String payload,
                             String templateData) {
        List<CheckIssue> issues = CHECKER.checkMapping(json(mapping), node(payload),
                templateData == null ? null : node(templateData));

        assertThat(issues).extracting(CheckIssue::rule, CheckIssue::location).containsExactly(tuple(rule, location));
        assertThat(issues.getFirst().step()).isEqualTo(Step.MAPPING);
        assertThat(issues.getFirst().severity()).isEqualTo(rule.severity());
    }

    static Stream<Arguments> mappingCases() {
        return Stream.of(
                arguments("bad path", Rule.INVALID_MAPPING, "a",
                        "{'transform':{'a':'X..Y'}}", "{}", null),
                arguments("unknown system function", Rule.INVALID_MAPPING, "a",
                        "{'transform':{'a':'system.tomorrow()'}}", "{}", null),
                arguments("system call without dateFormats", Rule.INVALID_MAPPING, "a",
                        "{'transform':{'a':'system.today()'}}", "{}", null),
                arguments("not JSON", Rule.INVALID_MAPPING, "mapping",
                        "{", "{}", null),

                arguments("missing path", Rule.PATH_NOT_IN_PAYLOAD, "a",
                        "{'transform':{'a':'X.Y'}}", "{'X':{}}", null),
                arguments("missing from path", Rule.PATH_NOT_IN_PAYLOAD, "rows",
                        "{'transform':{'rows':{'from':'R','map':{'v':'V'}}}}", "{}", null),
                arguments("from path not a list", Rule.PATH_NOT_IN_PAYLOAD, "rows",
                        "{'transform':{'rows':{'from':'R','map':{'v':'V'}}}}", "{'R':'x'}", null),
                arguments("path missing from every row", Rule.PATH_NOT_IN_PAYLOAD, "rows.v",
                        "{'transform':{'rows':{'from':'R','map':{'v':'V'}}}}", "{'R':[{'W':1},{'W':2}]}", null),
                arguments("pick-one inner path", Rule.PATH_NOT_IN_PAYLOAD, "addr.city",
                        "{'transform':{'addr':{'from':'A','select':{'T':'home'},'map':{'city':'City'}}}}",
                        "{'A':[{'T':'home'}]}", null),

                arguments("template key not mapped", Rule.FIELD_NOT_MAPPED, "b",
                        "{'transform':{'a':'A'}}", "{'A':1}", "{'a':1,'b':2}"),
                arguments("row key not mapped", Rule.FIELD_NOT_MAPPED, "rows.w",
                        "{'transform':{'rows':{'from':'R','map':{'v':'V'}}}}", "{'R':[{'V':1}]}",
                        "{'rows':[{'v':1},{'v':2,'w':3}]}"),
                arguments("pick-one key not mapped", Rule.FIELD_NOT_MAPPED, "addr.pin",
                        "{'transform':{'addr':{'from':'A','select':{},'map':{'city':'C'}}}}", "{'A':{'C':'x'}}",
                        "{'addr':{'city':'x','pin':'1'}}"),

                arguments("scalar vs array", Rule.SHAPE_MISMATCH, "a",
                        "{'transform':{'a':'A'}}", "{'A':'x'}", "{'a':['x']}"),
                arguments("list vs object", Rule.SHAPE_MISMATCH, "rows",
                        "{'transform':{'rows':{'from':'R','map':{'v':'V'}}}}", "{'R':[{'V':1}]}", "{'rows':{'v':1}}"),
                arguments("inside a row", Rule.SHAPE_MISMATCH, "rows.v",
                        "{'transform':{'rows':{'from':'R','map':{'v':'V'}}}}", "{'R':[{'V':{'x':1}}]}",
                        "{'rows':[{'v':1}]}"));
    }

    // Test data is incomplete by nature: a null or empty list in the sample is not a problem
    @Test
    void nullAndEmptySamplesAreNotReported() {
        List<CheckIssue> issues = CHECKER.checkMapping(
                json("{'transform':{'a':'A','rows':{'from':'R','map':{'v':'V'}}}}"),
                node("{'A':null,'R':[]}"), node("{'a':'x','rows':[{'v':'1'}]}"));

        assertThat(issues).isEmpty();
    }

    @Test
    void templateDataIsOptional() {
        assertThat(CHECKER.checkMapping(json("{'transform':{'a':'A'}}"), node("{'A':1}"), null)).isEmpty();
    }

    // ---- CONTRACT step ----

    @ParameterizedTest(name = "{1}: {0}")
    @MethodSource("contractCases")
    void reportsContractRules(String scenario, Rule rule, String location, String mapping, String contract) {
        List<CheckIssue> issues = CHECKER.checkContract(json(mapping), contract == null ? null : json(contract));

        assertThat(issues).extracting(CheckIssue::rule, CheckIssue::location).containsExactly(tuple(rule, location));
        assertThat(issues.getFirst().severity()).isEqualTo(Severity.ERROR);
    }

    static Stream<Arguments> contractCases() {
        String rowsMapping = "{'transform':{'rows':{'from':'R','map':{'v':'V'}}}}";
        return Stream.of(
                arguments("no contract", Rule.CONTRACT_MISSING, "contract", "{'transform':{}}", null),
                arguments("blank contract", Rule.CONTRACT_MISSING, "contract", "{'transform':{}}", " "),
                arguments("unknown type", Rule.INVALID_CONTRACT, "a",
                        "{'transform':{'a':'A'}}", "{'fields':{'a':{'type':'text'}}}"),
                arguments("array without items", Rule.INVALID_CONTRACT, "a",
                        "{'transform':{'a':'A'}}", "{'fields':{'a':{'type':'array'}}}"),
                arguments("bad mapping", Rule.INVALID_MAPPING, "a",
                        "{'transform':{'a':'A..'}}", "{'fields':{'a':{'type':'string'}}}"),

                arguments("extra key", Rule.MAPPING_NOT_IN_CONTRACT, "b",
                        "{'transform':{'a':'A','b':'B'}}", "{'fields':{'a':{'type':'string'}}}"),
                arguments("extra key in a row", Rule.MAPPING_NOT_IN_CONTRACT, "rows.w",
                        "{'transform':{'rows':{'from':'R','map':{'v':'V','w':'W'}}}}",
                        "{'fields':{'rows':{'type':'array','items':{'type':'object','fields':{'v':{'type':'string'}}}}}}"),

                arguments("required not mapped", Rule.REQUIRED_NOT_MAPPED, "b",
                        "{'transform':{'a':'A'}}",
                        "{'fields':{'a':{'type':'string'},'b':{'type':'string','required':true}}}"),
                arguments("required mapped to null", Rule.REQUIRED_NOT_MAPPED, "a",
                        "{'transform':{'a':null}}", "{'fields':{'a':{'type':'string','required':true}}}"),
                arguments("required in a row", Rule.REQUIRED_NOT_MAPPED, "rows.x",
                        rowsMapping,
                        "{'fields':{'rows':{'type':'array','items':{'type':'object','fields':"
                                + "{'v':{'type':'string'},'x':{'type':'number','required':true}}}}}}"),

                arguments("list form on array of string", Rule.CONTRACT_SHAPE_MISMATCH, "rows",
                        rowsMapping, "{'fields':{'rows':{'type':'array','items':{'type':'string'}}}}"),
                arguments("pick-one on string", Rule.CONTRACT_SHAPE_MISMATCH, "a",
                        "{'transform':{'a':{'from':'A','select':{},'map':{'v':'V'}}}}",
                        "{'fields':{'a':{'type':'string'}}}"),
                arguments("plain path on object", Rule.CONTRACT_SHAPE_MISMATCH, "a",
                        "{'transform':{'a':'A'}}",
                        "{'fields':{'a':{'type':'object','fields':{'v':{'type':'string'}}}}}"),
                arguments("plain path on array of object", Rule.CONTRACT_SHAPE_MISMATCH, "rows",
                        "{'transform':{'rows':'R'}}",
                        "{'fields':{'rows':{'type':'array','items':{'type':'object','fields':{'v':{'type':'string'}}}}}}"),
                arguments("date without dateFormats", Rule.CONTRACT_SHAPE_MISMATCH, "d",
                        "{'transform':{'d':'D'}}", "{'fields':{'d':{'type':'date'}}}"),
                arguments("datetime without dateFormats", Rule.CONTRACT_SHAPE_MISMATCH, "rows.at",
                        "{'dateFormats':{'date':'yyyyMMdd'},'transform':{'rows':{'from':'R','map':{'at':'T'}}}}",
                        "{'fields':{'rows':{'type':'array','items':{'type':'object','fields':{'at':{'type':'datetime'}}}}}}"));
    }

    @Test
    void plainPathOnArrayOfStringIsFine() {
        assertThat(CHECKER.checkContract(json("{'transform':{'lines':'L'}}"),
                json("{'fields':{'lines':{'type':'array','items':{'type':'string'},'required':true}}}"))).isEmpty();
    }

    // ---- checkAll ----

    @Test
    void checkAllReportsEveryStep() {
        List<CheckIssue> issues = CHECKER.checkAll("<html><script/></html>",
                json("{'transform':{'a':'A','b':'B'}}"), json("{'fields':{'a':{'type':'string'}}}"));

        assertThat(issues).extracting(CheckIssue::rule)
                .containsExactly(Rule.SCRIPT, Rule.MAPPING_NOT_IN_CONTRACT);
    }

    // The full load is a safety net: every check it runs is also run by a step above, so no input reaches it today.
    // A parser whose parse() alone fails stands in for a future rule only the generate path has.
    @Test
    void checkAllRunsTheGeneratePathLoad() {
        DocumentDefinitionParser parser = spy(new DocumentDefinitionParser(JSON));
        doThrow(new InvalidDefinitionException("only the full load sees this"))
                .when(parser).parse(any(), any(), anyInt(), any(), any(), any());

        List<CheckIssue> issues = new TemplateChecker(parser, CLOCK).checkAll("<html/>",
                json("{'transform':{'a':'A'}}"), json("{'fields':{'a':{'type':'string'}}}"));

        assertThat(issues).singleElement().satisfies(issue -> {
            assertThat(issue.rule()).isEqualTo(Rule.DEFINITION_INVALID);
            assertThat(issue.message()).isEqualTo("only the full load sees this");
        });
    }

    @Test
    void checkAllDoesNotRepeatAnIssueAsDefinitionInvalid() {
        List<CheckIssue> issues = CHECKER.checkAll("<html/>", json("{'transform':{'a':'A..'}}"),
                json("{'fields':{'a':{'type':'string'}}}"));

        assertThat(issues).extracting(CheckIssue::rule).containsExactly(Rule.INVALID_MAPPING);
    }

    @Test
    void checkAllWithoutContract() {
        assertThat(CHECKER.checkAll("<html/>", json("{'transform':{}}"), null))
                .extracting(CheckIssue::rule).containsExactly(Rule.CONTRACT_MISSING);
    }
}
