package com.joshsoftware.templateDrivenDocumentService.engine.config.check;

import org.w3c.dom.Attr;
import org.w3c.dom.Comment;
import org.w3c.dom.Document;
import org.w3c.dom.DocumentType;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.Text;
import org.xml.sax.ErrorHandler;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// HTML step: the template must be well-formed XHTML that can only print escaped values,
// runs no script, includes no other template and loads nothing from outside itself
final class HtmlRules {

    private static final String TH_NAMESPACE = "http://www.thymeleaf.org";
    private static final String DATA_TH = "data-th-";

    private static final Set<String> INCLUDE_ATTRS = Set.of("insert", "replace", "include", "substituteby");
    private static final Set<String> URL_ATTRS = Set.of("src", "href", "srcset", "background", "poster", "data",
            "action", "formaction", "cite", "longdesc", "usemap", "manifest", "codebase", "profile");
    private static final Set<String> SET_ATTR_ATTRS = Set.of("attr", "attrappend", "attrprepend");
    private static final Set<String> DATA_URI_TYPES = Set.of("image/png", "image/jpeg", "font/ttf", "font/otf");

    // __${...}__ preprocessing builds an expression from data, so data could become code
    private static final Pattern PREPROCESSING = Pattern.compile("__\\s*[$*#@~]\\{");
    // [[...]] is escaped, [(...)] is not; both are expressions
    private static final Pattern INLINE_EXPRESSION = Pattern.compile("\\[\\[(.*?)]]|\\[\\((.*?)\\)]", Pattern.DOTALL);
    private static final Pattern STRING_LITERAL = Pattern.compile("'(?:[^'\\\\]|\\\\.)*'");
    private static final Pattern FRAGMENT = Pattern.compile("~\\{");
    private static final List<UnsafePattern> UNSAFE = List.of(
            new UnsafePattern(Pattern.compile("\\bT\\s*\\("), "type reference T(...)"),
            new UnsafePattern(Pattern.compile("\\bnew\\s+[A-Za-z_$][\\w$.]*\\s*\\("), "object creation with new"),
            new UnsafePattern(Pattern.compile("@[A-Za-z_$]"), "bean reference @name"),
            new UnsafePattern(Pattern.compile("#(ctx|vars|root|execInfo|request|response|session|servletContext"
                    + "|httpServletRequest|httpSession)\\b"), "context object #%s"));
    // th:attr="onclick=..., src=..."
    private static final Pattern SET_ATTR = Pattern.compile("(?:^|,)\\s*([\\w:-]+)\\s*=");
    private static final Pattern CSS_URL = Pattern.compile("url\\(\\s*(['\"]?)(.*?)\\1\\s*\\)",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern CSS_IMPORT = Pattern.compile("@import\\s+(?:url\\(\\s*)?(['\"]?)([^'\")\\s;]*)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern NOT_PRINTED = Pattern.compile("[\\s\\x00-\\x1f]");

    private record UnsafePattern(Pattern pattern, String what) {
    }

    private final List<CheckIssue> issues = new ArrayList<>();

    private HtmlRules() {
    }

    static List<CheckIssue> check(String html) {
        if (html == null || html.isBlank()) {
            return List.of(CheckIssue.of(Rule.NOT_WELL_FORMED, "template", "template is empty"));
        }
        Document document;
        try {
            document = parse(html);
        } catch (SAXParseException e) {
            return List.of(CheckIssue.of(Rule.NOT_WELL_FORMED,
                    "line %d, column %d".formatted(e.getLineNumber(), e.getColumnNumber()), e.getMessage()));
        } catch (SAXException e) {
            return List.of(CheckIssue.of(Rule.NOT_WELL_FORMED, "template", e.getMessage()));
        }
        HtmlRules rules = new HtmlRules();
        rules.checkDoctype(document.getDoctype());
        rules.walk(document.getDocumentElement());
        return List.copyOf(rules.issues);
    }

    // ---- parsing ----

    // Well-formed XML, namespace aware (so th: needs xmlns:th); never fetches a DTD or expands an external entity
    private static Document parse(String html) throws SAXException {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            DocumentBuilder builder = factory.newDocumentBuilder();
            builder.setErrorHandler(new RethrowingErrorHandler());
            return builder.parse(new InputSource(new StringReader(html)));
        } catch (ParserConfigurationException e) {
            throw new IllegalStateException("XML parser does not support the secure settings", e);
        } catch (IOException e) {
            // Reading a String cannot fail; an external resource would have been refused above
            throw new SAXException(e.getMessage(), e);
        }
    }

    // The default handler prints to stderr and carries on; fail on the first error instead
    private static final class RethrowingErrorHandler implements ErrorHandler {

        @Override
        public void warning(SAXParseException e) {
        }

        @Override
        public void error(SAXParseException e) throws SAXParseException {
            throw e;
        }

        @Override
        public void fatalError(SAXParseException e) throws SAXParseException {
            throw e;
        }
    }

    // <!DOCTYPE html> is fine; an internal subset can declare entities, so it is refused
    private void checkDoctype(DocumentType doctype) {
        if (doctype != null && doctype.getInternalSubset() != null && !doctype.getInternalSubset().isBlank()) {
            add(Rule.NOT_WELL_FORMED, "DOCTYPE", "DOCTYPE must not declare entities or an internal subset");
        }
    }

    // ---- walking ----

    private void walk(Element element) {
        String path = path(element);
        if ("script".equalsIgnoreCase(element.getLocalName())) {
            add(Rule.SCRIPT, path, "<script> is not allowed");
        }
        if ("link".equalsIgnoreCase(element.getLocalName())
                && element.getAttribute("rel").toLowerCase(Locale.ROOT).contains("stylesheet")) {
            add(Rule.EXTERNAL_URL, path, "<link rel=\"stylesheet\"> is not allowed: put the CSS in a <style> element");
        }
        NamedNodeMap attributes = element.getAttributes();
        for (int i = 0; i < attributes.getLength(); i++) {
            checkAttribute((Attr) attributes.item(i), path);
        }
        boolean isStyle = "style".equalsIgnoreCase(element.getLocalName());
        for (Node child = element.getFirstChild(); child != null; child = child.getNextSibling()) {
            switch (child) {
                case Element e -> walk(e);
                // Text also covers CDATA sections
                case Text text -> checkText(text.getData(), path, isStyle);
                case Comment comment -> checkComment(comment.getData(), path);
                default -> {
                }
            }
        }
    }

    private void checkAttribute(Attr attr, String elementPath) {
        String name = attrName(attr);
        String value = attr.getValue();
        String location = elementPath + "@" + attr.getName();
        String thName = thymeleafName(attr);

        if (name.startsWith("on") || (thName != null && thName.startsWith("on"))) {
            add(Rule.SCRIPT, location, "event handler attributes (on*) are not allowed");
        }
        if (isScriptUrl(value)) {
            add(Rule.SCRIPT, location, "javascript: URLs are not allowed");
        }
        if (PREPROCESSING.matcher(value).find()) {
            add(Rule.UNESCAPED_OUTPUT, location, "__...__ preprocessing is not allowed");
        }
        if (thName != null) {
            checkThymeleafAttribute(thName, value, location);
        } else if (URL_ATTRS.contains(name)) {
            checkUrl(value, location);
        } else if (name.equals("style")) {
            checkCss(value, location);
        }
    }

    private void checkThymeleafAttribute(String thName, String value, String location) {
        if (thName.equals("utext")) {
            add(Rule.UNESCAPED_OUTPUT, location, "th:utext prints unescaped HTML: use th:text");
        }
        if (INCLUDE_ATTRS.contains(thName)) {
            add(Rule.TEMPLATE_INCLUDE, location, "th:%s includes another template".formatted(thName));
        }
        if (URL_ATTRS.contains(thName)) {
            add(Rule.EXTERNAL_URL, location, "th:%s builds a URL at render time: use a static data: URI".formatted(thName));
        }
        if (SET_ATTR_ATTRS.contains(thName)) {
            checkSetAttributes(value, location);
        }
        checkExpression(value, location);
    }

    // th:attr can set any attribute, so apply the same rules to the names it sets
    private void checkSetAttributes(String value, String location) {
        Matcher m = SET_ATTR.matcher(STRING_LITERAL.matcher(value).replaceAll("''"));
        while (m.find()) {
            String target = m.group(1).toLowerCase(Locale.ROOT);
            if (target.startsWith("on")) {
                add(Rule.SCRIPT, location, "th:attr sets event handler '%s'".formatted(target));
            } else if (URL_ATTRS.contains(target)) {
                add(Rule.EXTERNAL_URL, location, "th:attr sets URL attribute '%s' at render time".formatted(target));
            } else if (target.equals("style")) {
                add(Rule.EXTERNAL_URL, location, "th:attr sets style at render time");
            }
        }
    }

    private void checkExpression(String expression, String location) {
        // Text inside '...' is data, not code: "a@b.com" or 'new Card()' in a literal is harmless
        String code = STRING_LITERAL.matcher(expression).replaceAll("''");
        if (FRAGMENT.matcher(code).find()) {
            add(Rule.TEMPLATE_INCLUDE, location, "fragment expressions ~{...} are not allowed");
        }
        for (UnsafePattern unsafe : UNSAFE) {
            Matcher m = unsafe.pattern().matcher(code);
            if (m.find()) {
                String what = m.groupCount() > 0 ? unsafe.what().formatted(m.group(1)) : unsafe.what();
                add(Rule.UNSAFE_EXPRESSION, location, what + " is not allowed in expressions");
            }
        }
    }

    // Thymeleaf inlines [[...]] and [(...)] in element text, so they are expressions too
    private void checkText(String text, String elementPath, boolean isStyle) {
        if (PREPROCESSING.matcher(text).find()) {
            add(Rule.UNESCAPED_OUTPUT, elementPath, "__...__ preprocessing is not allowed");
        }
        Matcher m = INLINE_EXPRESSION.matcher(text);
        while (m.find()) {
            if (m.group(2) != null) {
                add(Rule.UNESCAPED_OUTPUT, elementPath, "[(...)] prints unescaped text: use [[...]] or th:text");
            }
            checkExpression(m.group(1) != null ? m.group(1) : m.group(2), elementPath);
        }
        if (isStyle) {
            checkCss(text, elementPath);
        }
    }

    // <!--/*/ ... /*/--> is a prototype-only comment: Thymeleaf parses its content as markup
    private void checkComment(String comment, String elementPath) {
        if (comment.startsWith("/*/")) {
            add(Rule.UNSAFE_EXPRESSION, elementPath,
                    "prototype-only comment <!--/*/ ... /*/--> is not allowed: Thymeleaf would run its content");
        }
    }

    private void checkCss(String css, String location) {
        Matcher url = CSS_URL.matcher(css);
        while (url.find()) {
            checkUrl(url.group(2), location);
        }
        Matcher imports = CSS_IMPORT.matcher(css);
        while (imports.find()) {
            checkUrl(imports.group(2), location);
        }
    }

    // ---- URLs ----

    // Everything the PDF needs is inside the template; an in-page "#anchor" link loads nothing
    private void checkUrl(String value, String location) {
        String url = value.strip();
        if (url.isEmpty() || url.startsWith("#") || isScriptUrl(url)) {
            return;
        }
        if (!url.regionMatches(true, 0, "data:", 0, 5)) {
            add(Rule.EXTERNAL_URL, location, "'%s' is not a data: URI".formatted(shorten(url)));
            return;
        }
        String problem = dataUriProblem(url);
        if (problem != null) {
            add(Rule.UNSAFE_DATA_URI, location, problem);
        }
    }

    // data:[<type>][;param]*;base64,<data> with an allowed type and data that decodes
    private static String dataUriProblem(String uri) {
        int comma = uri.indexOf(',');
        if (comma < 0) {
            return "data: URI has no data";
        }
        String[] meta = uri.substring(5, comma).toLowerCase(Locale.ROOT).split(";");
        String type = meta[0].strip();
        if (!DATA_URI_TYPES.contains(type)) {
            return "data: URI type '%s' is not allowed (image/png, image/jpeg, font/ttf, font/otf only)".formatted(type);
        }
        if (meta.length < 2 || !meta[meta.length - 1].strip().equals("base64")) {
            return "data: URI must be base64";
        }
        try {
            Base64.getDecoder().decode(NOT_PRINTED.matcher(uri.substring(comma + 1)).replaceAll(""));
        } catch (IllegalArgumentException e) {
            return "data: URI is not valid base64";
        }
        return null;
    }

    private static boolean isScriptUrl(String value) {
        String compact = NOT_PRINTED.matcher(value).replaceAll("").toLowerCase(Locale.ROOT);
        return compact.startsWith("javascript:") || compact.startsWith("vbscript:");
    }

    private static String shorten(String url) {
        return url.length() <= 80 ? url : url.substring(0, 77) + "...";
    }

    // ---- names and locations ----

    private static String attrName(Attr attr) {
        String local = attr.getLocalName() != null ? attr.getLocalName() : attr.getName();
        return local.toLowerCase(Locale.ROOT);
    }

    // "text" for th:text and data-th-text; null for any other attribute
    private static String thymeleafName(Attr attr) {
        if (TH_NAMESPACE.equals(attr.getNamespaceURI())) {
            return attrName(attr);
        }
        String name = attr.getName().toLowerCase(Locale.ROOT);
        return name.startsWith(DATA_TH) ? name.substring(DATA_TH.length()) : null;
    }

    // "/html/body/div[2]/img": the index only when the parent has more than one element of that name
    private static String path(Element element) {
        List<String> parts = new ArrayList<>();
        for (Node node = element; node instanceof Element e; node = node.getParentNode()) {
            parts.addFirst(e.getTagName() + index(e));
        }
        return "/" + String.join("/", parts);
    }

    private static String index(Element element) {
        if (!(element.getParentNode() instanceof Element parent)) {
            return "";
        }
        int position = 0;
        int count = 0;
        for (Node child = parent.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child instanceof Element sibling && sibling.getTagName().equals(element.getTagName())) {
                count++;
                if (sibling == element) {
                    position = count;
                }
            }
        }
        return count > 1 ? "[" + position + "]" : "";
    }

    private void add(Rule rule, String location, String message) {
        issues.add(CheckIssue.of(rule, location, message));
    }
}
