package com.joshsoftware.templateDrivenDocumentService.engine.config.check;

import com.joshsoftware.templateDrivenDocumentService.support.Fixtures;
import com.joshsoftware.templateDrivenDocumentService.support.TestTemplateInliner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Base64;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class HtmlRulesTest {

    private static final String PNG = "data:image/png;base64," + Base64.getEncoder().encodeToString(new byte[]{1, 2, 3});

    // XML allows single-quoted attributes, which keeps the table readable
    private static String page(String body) {
        return "<html xmlns='http://www.w3.org/1999/xhtml' xmlns:th='http://www.thymeleaf.org'>"
                + "<body>" + body + "</body></html>";
    }

    @Test
    void acceptsTheInlinedStatementTemplate() {
        assertThat(HtmlRules.check(TestTemplateInliner.inlinedStatementTemplate())).isEmpty();
    }

    // The raw template links styles.css and a relative image: that is what the inliner is for
    @Test
    void rejectsTheStatementTemplateBeforeInlining() {
        assertThat(HtmlRules.check(Fixtures.text("template.html")))
                .extracting(CheckIssue::rule)
                .containsOnly(Rule.EXTERNAL_URL);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("safeTemplates")
    void acceptsSafeTemplates(String scenario, String html) {
        assertThat(HtmlRules.check(html)).isEmpty();
    }

    static Stream<Arguments> safeTemplates() {
        return Stream.of(
                arguments("escaped text", page("<p th:text='${name}'>x</p>")),
                arguments("escaped inline", page("<p>Hello [[${name}]]</p>")),
                arguments("each and if", page("<p th:each='r : ${rows}' th:if='${r.amount != null}' th:text='${r.amount}'>x</p>")),
                arguments("temporals utility", page("<p th:text=\"${#temporals.format(d, 'dd MMM yyyy')}\">x</p>")),
                arguments("@ and new inside a literal", page("<p th:text=\"${'mail a@b.com for a new Card(s)'}\">x</p>")),
                arguments("png data uri", page("<img src='" + PNG + "'/>")),
                arguments("font in css", page("<style>@font-face { src: url('data:font/ttf;base64,AAEC'); }</style>")),
                arguments("in-page anchor", page("<a href='#summary'>Summary</a>")),
                arguments("html5 doctype", "<!DOCTYPE html>" + page("<p>x</p>")),
                arguments("cdata css", page("<style>/*<![CDATA[*/ p { color: red } /*]]>*/</style>")));
    }

    @ParameterizedTest(name = "{1}: {0}")
    @MethodSource("unsafeTemplates")
    void reportsEachRule(String scenario, Rule rule, String html) {
        List<CheckIssue> issues = HtmlRules.check(html);

        assertThat(issues).extracting(CheckIssue::rule).contains(rule);
        assertThat(issues).allSatisfy(issue -> {
            assertThat(issue.step()).isEqualTo(Step.HTML);
            assertThat(issue.severity()).isEqualTo(Severity.ERROR);
        });
    }

    static Stream<Arguments> unsafeTemplates() {
        return Stream.of(
                arguments("empty", Rule.NOT_WELL_FORMED, " "),
                arguments("unclosed tag", Rule.NOT_WELL_FORMED, page("<p>x")),
                arguments("th: without xmlns:th", Rule.NOT_WELL_FORMED, "<html><p th:text='${a}'>x</p></html>"),
                arguments("html entity", Rule.NOT_WELL_FORMED, page("<p>a&nbsp;b</p>")),
                arguments("internal subset", Rule.NOT_WELL_FORMED,
                        "<!DOCTYPE html [<!ENTITY x 'y'>]>" + page("<p>&x;</p>")),
                arguments("external entity", Rule.NOT_WELL_FORMED,
                        "<!DOCTYPE html [<!ENTITY x SYSTEM 'file:///etc/passwd'>]>" + page("<p>&x;</p>")),

                arguments("script element", Rule.SCRIPT, page("<script>alert(1)</script>")),
                arguments("svg script", Rule.SCRIPT,
                        page("<svg xmlns='http://www.w3.org/2000/svg'><script>alert(1)</script></svg>")),
                arguments("onclick", Rule.SCRIPT, page("<p onclick='x()'>x</p>")),
                arguments("th:onclick", Rule.SCRIPT, page("<p th:onclick='${a}'>x</p>")),
                arguments("javascript url", Rule.SCRIPT, page("<a href=' Java&#9;Script:x()'>x</a>")),
                arguments("th:attr onclick", Rule.SCRIPT, page("<p th:attr='title=${a}, onclick=${b}'>x</p>")),

                arguments("th:utext", Rule.UNESCAPED_OUTPUT, page("<p th:utext='${a}'>x</p>")),
                arguments("data-th-utext", Rule.UNESCAPED_OUTPUT, page("<p data-th-utext='${a}'>x</p>")),
                arguments("unescaped inline", Rule.UNESCAPED_OUTPUT, page("<p>[(${a})]</p>")),
                arguments("preprocessing", Rule.UNESCAPED_OUTPUT, page("<p th:text='${__${a}__}'>x</p>")),

                arguments("th:insert", Rule.TEMPLATE_INCLUDE, page("<div th:insert='~{other :: f}'/>")),
                arguments("th:replace", Rule.TEMPLATE_INCLUDE, page("<div th:replace='other'/>")),
                arguments("th:include", Rule.TEMPLATE_INCLUDE, page("<div th:include='other'/>")),
                arguments("fragment expression", Rule.TEMPLATE_INCLUDE, page("<div th:with='f=~{other}'/>")),

                arguments("T(", Rule.UNSAFE_EXPRESSION, page("<p th:text='${T(java.lang.Runtime).getRuntime()}'>x</p>")),
                arguments("new", Rule.UNSAFE_EXPRESSION, page("<p th:text='${new java.io.File(a)}'>x</p>")),
                arguments("bean", Rule.UNSAFE_EXPRESSION, page("<p th:text='${@dataSource}'>x</p>")),
                arguments("#ctx", Rule.UNSAFE_EXPRESSION, page("<p th:text='${#ctx.variableNames}'>x</p>")),
                arguments("#execInfo", Rule.UNSAFE_EXPRESSION, page("<p th:text='${#execInfo.templateName}'>x</p>")),
                arguments("#request", Rule.UNSAFE_EXPRESSION, page("<p th:text='${#request}'>x</p>")),
                arguments("unsafe inline", Rule.UNSAFE_EXPRESSION, page("<p>[[${T(java.lang.System).exit(0)}]]</p>")),
                arguments("prototype-only comment", Rule.UNSAFE_EXPRESSION, page("<!--/*/ <p th:text='${a}'/> /*/-->")),

                arguments("http image", Rule.EXTERNAL_URL, page("<img src='https://example.com/a.png'/>")),
                arguments("relative image", Rule.EXTERNAL_URL, page("<img src='a.png'/>")),
                arguments("stylesheet link", Rule.EXTERNAL_URL, page("<link rel='stylesheet' href='" + PNG + "'/>")),
                arguments("css url", Rule.EXTERNAL_URL, page("<style>p { background: url(http://x/y.png) }</style>")),
                arguments("css import", Rule.EXTERNAL_URL, page("<style>@import 'other.css';</style>")),
                arguments("style attribute url", Rule.EXTERNAL_URL, page("<p style='background:url(a.png)'>x</p>")),
                arguments("th:src", Rule.EXTERNAL_URL, page("<img th:src='${logo}'/>")),
                arguments("xlink:href", Rule.EXTERNAL_URL, page(
                        "<svg xmlns='http://www.w3.org/2000/svg' xmlns:xlink='http://www.w3.org/1999/xlink'>"
                                + "<image xlink:href='http://x/y.png'/></svg>")),

                arguments("svg data uri", Rule.UNSAFE_DATA_URI, page("<img src='data:image/svg+xml;base64,PHN2Zz4='/>")),
                arguments("html data uri", Rule.UNSAFE_DATA_URI, page("<img src='data:text/html;base64,PHA+'/>")),
                arguments("not base64", Rule.UNSAFE_DATA_URI, page("<img src='data:image/png,abc'/>")),
                arguments("bad base64", Rule.UNSAFE_DATA_URI, page("<img src='data:image/png;base64,@@@'/>")));
    }

    @Test
    void locatesTheElementAndAttribute() {
        List<CheckIssue> issues = HtmlRules.check(page("<div><p>a</p><p><img src='x.png'/></p></div>"));

        assertThat(issues).singleElement().extracting(CheckIssue::location).isEqualTo("/html/body/div/p[2]/img@src");
    }

    @Test
    void locatesParseErrorsByLineAndColumn() {
        assertThat(HtmlRules.check("<html>\n<p>\n</html>"))
                .singleElement()
                .satisfies(issue -> assertThat(issue.location()).startsWith("line 3, column"));
    }
}
