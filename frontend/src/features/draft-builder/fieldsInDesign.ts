const THYMELEAF_ATTRIBUTE = /^(?:data-)?th[:-]/;
const STRING_LITERAL = /'(?:[^'\\]|\\.)*'/g;
// ${field} and *{field}, once string literals are gone
const EXPRESSION = /([$*])\{([^{}]*)\}/g;
const INLINE_EXPRESSION = /\[\[(.*?)\]\]|\[\((.*?)\)\]/gs;
// What a list filter or projection reads is relative to the list, not a field name
const LIST_SELECTION = /\.[?!^$]\[[^\]]*\]/g;
// A dotted name, not part of #temporals, a method result or another word; "(" marks a method call
const FIELD_PATH =
  /(?<![\w.#@'])([A-Za-z_]\w*(?:\[\d+\])?(?:\??\.[A-Za-z_]\w*(?:\[\d+\])?)*)(\s*\()?/g;
const KEYWORDS = new Set(
  'null true false and or not eq ne lt gt le ge div mod new instanceof matches between T'.split(
    ' ',
  ),
);
const EACH = /^\s*(\w+)\s*(?:,\s*(\w+)\s*)?:\s*(.*)$/s;
const WITH_NAME = /(?:^|,)\s*(\w+)\s*=/g;

// Local names from th:each and th:with; null when a name is not a field, such as a loop counter
type Scope = ReadonlyMap<string, string | null>;

// Replaces a local name at the start of the path with the field it stands for
function resolvePath(rawPath: string, scope: Scope): string | null {
  const path = rawPath.replaceAll('?.', '.').replace(/\[\d+\]/g, '[]');
  const root = /^\w+/.exec(path)?.[0] ?? '';
  if (!scope.has(root)) return path;
  const target = scope.get(root);
  return target ? target + path.slice(root.length) : null;
}

function pathsIn(text: string, scope: Scope, selected: string | null): string[] {
  const paths: string[] = [];
  const code = text.replace(STRING_LITERAL, "''").replace(LIST_SELECTION, '');
  for (const [, type, body = ''] of code.matchAll(EXPRESSION)) {
    for (const [, name = '', call] of body.matchAll(FIELD_PATH)) {
      // amount.toPlainString( reads amount; a bare name( is a function
      const field = call ? name.split('.').slice(0, -1).join('.').replace(/\?$/, '') : name;
      if (!field || KEYWORDS.has(field)) continue;
      const path = type === '*' && selected ? `${selected}.${field}` : resolvePath(field, scope);
      if (path) paths.push(path);
    }
  }
  return paths;
}

function attributesOf(element: Element): Map<string, string> {
  const attributes = new Map<string, string>();
  for (const { name, value } of Array.from(element.attributes)) {
    if (THYMELEAF_ATTRIBUTE.test(name)) {
      attributes.set(name.replace(THYMELEAF_ATTRIBUTE, ''), value);
    }
  }
  return attributes;
}

function collect(element: Element, outer: Scope, outerSelected: string | null, found: Set<string>) {
  const scope = new Map(outer);
  let selected = outerSelected;
  const attributes = attributesOf(element);
  const read = (text: string): string[] => {
    const paths = pathsIn(text, scope, selected);
    paths.forEach((path) => found.add(path));
    return paths;
  };

  // Thymeleaf runs th:each first, then th:with and th:object, so the other attributes see their names
  const [, item, counter, list = ''] = EACH.exec(attributes.get('each') ?? '') ?? [];
  if (item) {
    const [listPath] = read(list);
    scope.set(item, listPath ? `${listPath}[]` : null);
    scope.set(counter ?? `${item}Stat`, null);
  }
  const locals = attributes.get('with');
  if (locals) {
    read(locals);
    for (const [, name = ''] of locals.replace(STRING_LITERAL, "''").matchAll(WITH_NAME)) {
      scope.set(name, null);
    }
  }
  const object = attributes.get('object');
  if (object) selected = read(object)[0] ?? null;

  attributes.forEach((value, name) => {
    if (!['each', 'with', 'object'].includes(name)) read(value);
  });
  for (const child of Array.from(element.childNodes)) {
    if (child instanceof Element) collect(child, scope, selected, found);
    else if (child.nodeType === Node.TEXT_NODE) {
      for (const [, escaped, unescaped] of (child.textContent ?? '').matchAll(INLINE_EXPRESSION)) {
        read(escaped ?? unescaped ?? '');
      }
    }
  }
}

// The template fields a design prints or tests, such as "transactions[].amount", in page order.
// A guide for the author, not a check. Null when the HTML is not well formed.
export function fieldsInDesign(templateHtml: string): string[] | null {
  // Parsed only: DOMParser runs no script and loads nothing
  const page = new DOMParser().parseFromString(templateHtml, 'application/xhtml+xml');
  if (page.getElementsByTagName('parsererror').length > 0) return null;
  const found = new Set<string>();
  collect(page.documentElement, new Map(), null, found);
  const paths = [...new Set([...found].map((path) => path.replace(/\[\]$/, '')))];
  // address and transactions are implied by the fields inside them
  return paths.filter(
    (path) => !paths.some((other) => other.startsWith(`${path}.`) || other.startsWith(`${path}[]`)),
  );
}
