# pcommon-text

Zero-dependency, Unicode-aware text processing for Java 25: fluent splitting and joining, named and positional
templates, code-point and grapheme utilities, wildcard matching, character matchers, case conversion, and single-pass
escapers.

## Features

- **Splitting & joining (`split`)**: Immutable fluent `Splitter` (by char, string, `CharMatcher`, regex `Pattern`, or
  fixed code-point length) and `Joiner` (with `skipNulls`, `useForNull`, `prefix`/`suffix`), both with `Map` key-value
  support.
- **Templates & formatting (`format`)**: Pre-parsed `TextTemplate` (`${name}` / `${name:default}` with custom delimiters
  and escaping) and single-pass positional `StringFormatter` (`{}` and `{0}`).
- **Unicode & grapheme clusters (`unicode`)**: `UnicodeUtils` for code-point counting/slicing/reversing, extended
  grapheme cluster counting and slicing (keeping multi-code-point Emoji intact), and NFC/NFD/NFKC/NFKD normalization;
  `TextWidth` for terminal column width measurement, padding, truncation, and wrapping.
- **Tables & trees (`table`, `table.render`, `tree`, `tree.render`)**: Immutable `TextTable` and `TextTree` snapshots
  with configurable styles (`TableStyle`, `TreeStyle`), column alignment/overflow rules (`Alignment`, `Overflow`), and
  plain-text, GitHub Flavored Markdown, and escaped HTML renderers.
- **Matching (`match`)**: Code-point `CharMatcher` (implements `IntPredicate`) and polynomial-time, ReDoS-safe
  `WildcardMatcher` (implements `Predicate<String>`).
- **Naming conventions (`naming`)**: `CaseFormat` converting between 11 camel, snake, kebab, and space formats with
  acronym and digit boundary detection.
- **Escaping (`escape`)**: Single-pass `Escaper` with built-in `htmlText()`, `htmlAttribute()`, `javaString()`,
  `jsonString()`, and custom rule builders.

## Installation

> The current development version is `1.0.0-SNAPSHOT` and targets **JDK 25**. Run `mvn clean install` from the
> repository root first to install the parent POM and modules into your local Maven repository.

### Maven

```xml
<dependency>
    <groupId>io.github.piscescup</groupId>
    <artifactId>pcommon-text</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

### Gradle (Kotlin DSL)

```kotlin
implementation("io.github.piscescup:pcommon-text:1.0.0-SNAPSHOT")
```

To include every `pcommon` module at once, depend on `io.github.piscescup:pcommon-lib` instead.

## Dependencies

- **Project modules**: None (leaf module).
- **Third-party runtime dependencies**: None (pure JDK 25 standard library).

## Quick Start

Slice strings safely by user-perceived grapheme clusters and render a reusable template:

```java
import io.github.piscescup.pcommon.text.format.TextTemplate;
import io.github.piscescup.pcommon.text.unicode.UnicodeUtils;
import java.util.Map;

String emoji = UnicodeUtils.substringByGraphemes("A👩‍💻B", 1, 2); // "👩‍💻"

var greeting = TextTemplate.of("Hello, ${user:guest}! Badge: ${badge}");
String message = greeting.render(Map.of("badge", emoji));
// "Hello, guest! Badge: 👩‍💻"
```

## Examples

### Splitting & Joining (`Splitter` & `Joiner`)

```java
import io.github.piscescup.pcommon.text.match.CharMatcher;
import io.github.piscescup.pcommon.text.split.Joiner;
import io.github.piscescup.pcommon.text.split.Splitter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Fluent splitting (empty pieces are kept unless omitEmptyStrings() is enabled)
List<String> tags = Splitter.on(',')
        .trimResults()
        .omitEmptyStrings()
        .split(" java, , 25 , ");
// ["java", "25"]

// Split with a limit (final piece retains the remaining unsplit text, trimmed)
List<String> header = Splitter.on(':').trimResults().limit(2).split("Host: example.com:8080");
// ["Host", "example.com:8080"]

// Split by fixed Unicode code-point count or CharMatcher
List<String> chunks = Splitter.fixedLength(2).split("A🌊B🔥"); // ["A🌊", "B🔥"]
List<String> words = Splitter.on(CharMatcher.whitespace()).omitEmptyStrings().split("a  b\tc");
// ["a", "b", "c"]

// Parse key-value maps (preserves encounter order; rejects duplicate/empty keys)
Map<String, String> params = Splitter.on('&')
        .trimResults()
        .omitEmptyStrings()
        .withKeyValueSeparator('=')
        .split("mode=fast & retries=3");
// {mode=fast, retries=3}

// Fluent joining with null handling and prefix/suffix
String csv = Joiner.on(", ").skipNulls().prefix("[").suffix("]").join("a", null, "b");
// "[a, b]"

Map<String, Object> attrs = new LinkedHashMap<>();
attrs.put("host", "localhost");
attrs.put("port", 8080);
String query = Joiner.on('&').withKeyValueSeparator('=').join(attrs);
// "host=localhost&port=8080"
```

- Every configured `Splitter` and `Joiner` is immutable and thread-safe; modifiers return new instances.
- `Splitter.split(...)` returns an unmodifiable `List<String>`; `splitToStream(...)` splits lazily over a snapshot of
  the input.
- `Splitter.onPattern(...)` rejects patterns that match the empty string (`""`).
- In `Joiner`, `skipNulls()` and `useForNull(...)` are mutually exclusive (combining them throws
  `IllegalStateException`). Without either, `null` elements throw `NullPointerException`.

### Named Templates & Positional Formatting (`TextTemplate` & `StringFormatter`)

```java
import io.github.piscescup.pcommon.text.format.StringFormatter;
import io.github.piscescup.pcommon.text.format.TextTemplate;
import java.util.Map;

// Named placeholders with optional defaults and backslash escaping
TextTemplate urlTemplate = TextTemplate.of("https://${host}:${port:443}/api/\\${version}");
String url = urlTemplate.render(Map.of("host", "example.com"));
// "https://example.com:443/api/${version}"

// Custom delimiters and dynamic resolver function (default text preserves whitespace)
TextTemplate mustache = TextTemplate.builder().prefix("{{").suffix("}}").build("Hi {{ name:there }}");
String greeting = mustache.render(name -> name.equals("name") ? "Alice" : null);
// "Hi Alice"

// Positional formatting: sequential {} and 0-based indexed {n}
String log = StringFormatter.format("[{}] User {0} performed {} (escaped \\{})", "alice", "login");
// "[alice] User alice performed login (escaped {})"
```

- `TextTemplate` parses placeholders once and can be rendered concurrently across threads.
- Defaults in `TextTemplate` apply only when the resolved value is `null` (an empty string `""` is preserved). Inserted
  values are written literally and never re-parsed.
- In `StringFormatter`, `{n}` reads `arguments[n]` without advancing the sequential `{}` cursor; malformed braces like
  `{name}` remain literal.

### Unicode Code Points, Graphemes & Normalization (`UnicodeUtils`)

```java
import io.github.piscescup.pcommon.text.unicode.UnicodeUtils;

String text = "Hi 👩‍💻!";
int codePoints = UnicodeUtils.codePointCount(text); // 7 (ZWJ sequence has multiple code points)
int graphemes = UnicodeUtils.graphemeCount(text);   // 5 ("H", "i", " ", "👩‍💻", "!")

String third = UnicodeUtils.substringByGraphemes(text, 3, 4); // "👩‍💻"
String reversed = UnicodeUtils.reverseByCodePoints("A🌊B");   // "B🌊A"

// Normalization forms: NFC, NFD, NFKC, NFKD
String decomposed = "e\u0301";
String composed = UnicodeUtils.normalizeNFC(decomposed); // "é" (U+00E9)
```

- `substringByCodePoints` and `substringByGraphemes` use 0-based inclusive start and exclusive end indices, throwing
  `IndexOutOfBoundsException` on invalid ranges.
- `reverseByCodePoints` preserves surrogate pairs; combining marks reverse as independent code points.

### Character & Wildcard Matching (`CharMatcher` & `WildcardMatcher`)

```java
import io.github.piscescup.pcommon.text.match.CharMatcher;
import io.github.piscescup.pcommon.text.match.WildcardMatcher;
import java.util.List;

// Composable code-point CharMatcher
CharMatcher digits = CharMatcher.asciiDigit();
digits.retainFrom("Order #42-99");               // "4299"
CharMatcher.whitespace().collapseFrom("a  \tb", ' '); // "a b"
CharMatcher.anyOf("_-").trimFrom("__hello--");   // "hello"

CharMatcher hex = CharMatcher.asciiDigit()
        .or(CharMatcher.inRange('a', 'f'))
        .or(CharMatcher.inRange('A', 'F'));
hex.matchesAllOf("CAFEBABE");                    // true

// Compiled WildcardMatcher (* = 0+ code points, ? = 1 code point, \ escapes *, ?, \)
WildcardMatcher logMatcher = WildcardMatcher.compile("app-*.log");
List<String> matched = List.of("app-2026.log", "app.txt", "app-err.log").stream()
        .filter(logMatcher)
        .toList();
// ["app-2026.log", "app-err.log"]

WildcardMatcher.matches("file\\?.txt", "file?.txt"); // true (escaped '?')
```

- `WildcardMatcher` uses an iterative two-pointer algorithm over Unicode code points (no regex compilation),
  guaranteeing polynomial worst-case time even on adversarial patterns with many `*` wildcards.
- Both `*` and `?` match line breaks and path separators, and matching is case-sensitive.

### Naming Case Conversion (`CaseFormat`)

```java
import io.github.piscescup.pcommon.text.naming.CaseFormat;

CaseFormat.LOWER_SNAKE.convert("XMLHttpRequest");     // "xml_http_request"
CaseFormat.LOWER_CAMEL.convert("v2_HTTP_server");     // "v2HttpServer"
CaseFormat.UPPER_KEBAB.convert("maxRetryCount");      // "MAX-RETRY-COUNT"
CaseFormat.TITLE_SPACE.convert("hello_world-2026");   // "Hello World 2026"
CaseFormat.LOWER_SNAKE.convert("userProfileId", "."); // "user.profile.id"
```

- Word detection splits on `_`, `-`, whitespace, camelCase transitions, and acronym boundaries (`XMLHttp` -> `XML`,
  `Http`) using locale-independent `Locale.ROOT` case mapping.

### Single-Pass Escaping (`Escaper`)

```java
import io.github.piscescup.pcommon.text.escape.Escaper;

Escaper.htmlText().escape("<script>a & b</script>");
// "&lt;script&gt;a &amp; b&lt;/script&gt;"

Escaper.htmlAttribute().escape("a\"b'c");
// "a&quot;b&#39;c"

Escaper.jsonString().escape("line1\n\"quoted\"");
// "line1\\n\\\"quoted\\\""

Escaper custom = Escaper.builder()
        .addEscape('\t', "\\t")
        .addEscape('\r', "") // empty replacement strips the code point
        .build();
custom.escape("a\tb\r"); // "a\\tb"
```

- Built-in escapers produce inner text without surrounding quotes, run in a single pass without re-escaping replacement
  text, and return the original `String` instance when no code point matches.

### Terminal Display Width (`TextWidth`)

```java
import io.github.piscescup.pcommon.text.unicode.TextWidth;
import java.util.List;

int cols = TextWidth.widthOf("中e\u0301👩‍💻");  // 5
String padded = TextWidth.padEnd("中", 4);        // "中  "
String clipped = TextWidth.truncate("中国人", 3, "…"); // "中…"
List<String> lines = TextWidth.wrap("ab中文cd", 4);   // ["ab中", "文cd"]
```

- `TextWidth` measures JDK `\X` extended grapheme clusters: East Asian wide/fullwidth characters and emoji
  presentations occupy 2 columns; combining marks, format characters, and controls occupy 0.

### Tables & Trees (`TextTable` & `TextTree`)

```java
import io.github.piscescup.pcommon.text.table.Alignment;
import io.github.piscescup.pcommon.text.table.TableColumn;
import io.github.piscescup.pcommon.text.table.TableStyle;
import io.github.piscescup.pcommon.text.table.TextTable;
import io.github.piscescup.pcommon.text.table.render.PlainTextTableRenderer;
import io.github.piscescup.pcommon.text.tree.TextTree;
import io.github.piscescup.pcommon.text.tree.TreeStyle;
import io.github.piscescup.pcommon.text.tree.render.PlainTextTreeRenderer;
import java.util.List;

record User(String name, int age) {}

var table = TextTable.from(List.of(new User("Alice", 20), new User("Bob", 25)))
        .column("Name", User::name)
        .column(TableColumn.of("Age", User::age).align(Alignment.RIGHT))
        .build();

var tableRenderer = PlainTextTableRenderer.builder()
        .style(TableStyle.ROUNDED)
        .padding(1)
        .build();
String plainTable = table.render(tableRenderer);
String markdownTable = table.toMarkdown();

var tree = TextTree.builder("Department")
        .child("name = Software")
        .child("members", node -> node
                .table(table)
                .child("Alice", tasks -> tasks.child("Design").child("Review")))
        .build();

var treeRenderer = PlainTextTreeRenderer.builder()
        .style(TreeStyle.ASCII)
        .indent(3)
        .build();
String plainTree = tree.render(treeRenderer);
String htmlTree = tree.toHtml();
```

- Both `TextTable` and `TextTree` are immutable snapshots; rendering never revisits the original data source or re-runs
  column extractors.

## Package Overview

| Package | Key Types | Purpose |
| --- | --- | --- |
| `io.github.piscescup.pcommon.text.split` | `Splitter`, `Joiner` | Fluent string/map splitting and joining |
| `io.github.piscescup.pcommon.text.format` | `TextTemplate`, `StringFormatter` | Named templates with defaults and positional formatting |
| `io.github.piscescup.pcommon.text.unicode` | `UnicodeUtils`, `TextWidth` | Code points, extended grapheme clusters, normalization, and display-width layout |
| `io.github.piscescup.pcommon.text.match` | `CharMatcher`, `WildcardMatcher` | Code-point character matching/transforming and ReDoS-safe glob matching |
| `io.github.piscescup.pcommon.text.naming` | `CaseFormat` | Conversion across 11 camel, snake, kebab, and space naming styles |
| `io.github.piscescup.pcommon.text.escape` | `Escaper` | Single-pass HTML, Java, JSON, and custom code-point escaping |
| `io.github.piscescup.pcommon.text.table` | `TextTable`, `TableColumn`, `TableStyle`, `Alignment`, `Overflow` | Immutable tabular snapshots and column layout settings |
| `io.github.piscescup.pcommon.text.table.render` | `TableRenderer`, `PlainTextTableRenderer`, `MarkdownTableRenderer`, `HtmlTableRenderer` | Plain-text, Markdown, and HTML table renderers |
| `io.github.piscescup.pcommon.text.tree` | `TextTree`, `TreeStyle` | Immutable hierarchical trees with text and embedded table blocks |
| `io.github.piscescup.pcommon.text.tree.render` | `TreeRenderer`, `TreeTraversal`, `PlainTextTreeRenderer`, `MarkdownTreeRenderer`, `HtmlTreeRenderer` | Plain-text, Markdown, and HTML tree renderers and traversal |
