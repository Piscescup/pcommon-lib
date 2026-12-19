# pcommon-dump

Immutable, bounded snapshots of arbitrary Java values rendered as plain text, GitHub Flavored Markdown, or escaped HTML.

## Features

- **Bounded capture (`Dump`)**: Synchronous snapshot inspection with configurable row limits (`limit`), nesting depth
  (`maxDepth`), total node budget (`maxNodes`), and grapheme-bounded scalar truncation (`maxStringLength`).
- **Multiple renderers**: Export the same captured snapshot via `toPlainText()`, `toMarkdown()`, `toHtml()`,
  `toTable()`, or `toTree()` without re-reading the original object graph.
- **Property controls (`@DumpIgnore`, `@DumpName`)**: Exclude sensitive or side-effecting properties before invocation
  and customize display labels while preserving logical names for `include(...)` / `exclude(...)` filters.
- **Safe traversal**: Detects ancestor identity cycles, formats `Optional` values cleanly, supports custom type
  formatters via `format(Class, Function)`, and turns ordinary getter/formatter exceptions into error markers while
  letting `Error` and interrupted reads propagate.

## Installation

> The current development version is `1.0.0-SNAPSHOT` and targets **JDK 25**. Run `mvn clean install` from the
> repository root first to install the parent POM and modules into your local Maven repository.

### Maven

```xml
<dependency>
    <groupId>io.github.piscescup</groupId>
    <artifactId>pcommon-dump</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

### Gradle (Kotlin DSL)

```kotlin
implementation("io.github.piscescup:pcommon-dump:1.0.0-SNAPSHOT")
```

To include every `pcommon` module at once, depend on `io.github.piscescup:pcommon-lib` instead.

## Dependencies

- **Project modules (compile/runtime)**:
    - `io.github.piscescup:pcommon-lang` — `ClassUtils`, `FieldUtils`, `PropertyUtils`, and accessor resolution.
    - `io.github.piscescup:pcommon-text` — `TextTable`, `TextTree`, and display-width layout/rendering.
- **Third-party runtime dependencies**: None.
- **Compile-time only (`provided`)**: `org.jetbrains:annotations` (not required at runtime).

## Quick Start

Capture a list of records while hiding sensitive fields and export both plain text and Markdown:

```java
import io.github.piscescup.pcommon.dump.Dump;
import io.github.piscescup.pcommon.dump.DumpIgnore;
import io.github.piscescup.pcommon.dump.DumpName;
import java.util.List;

record User(
        @DumpName("Display name") String name,
        int age,
        @DumpIgnore String password
) {}

var users = List.of(
        new User("Alice", 25, "secret-1"),
        new User("Bob", 20, "secret-2")
);

Dump.print(users);

var snapshot = Dump.builder(users)
        .title("Users")
        .include("name", "age")
        .limit(10)
        .showTypes()
        .build();

String markdown = snapshot.toMarkdown();
String html = snapshot.toHtml();
```

## Examples

### Custom Formatters and Bounds

```java
import io.github.piscescup.pcommon.dump.Dump;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

record Order(long id, LocalDate createdAt, String notes) {}

var orders = List.of(new Order(101L, LocalDate.of(2026, 12, 15), "Express shipping"));
var dump = Dump.builder(orders)
        .title("Recent Orders")
        .maxDepth(3)
        .maxNodes(5_000)
        .maxStringLength(120)
        .format(LocalDate.class, date -> date.format(DateTimeFormatter.ISO_LOCAL_DATE))
        .exclude("notes")
        .build();

var table = dump.toTable();
var tree = dump.toTree();
```

- Default bounds are `limit = 100` entries per container, `maxDepth = 2` levels below the root, `maxNodes = 10_000`
  values, and `maxStringLength = 256` graphemes per scalar.
- `include(...)` and `exclude(...)` match case-sensitive logical property names before any `@DumpName` renaming.
  `@DumpIgnore` and `exclude(...)` always take precedence over `include(...)` and skip getters before they execute.
- `format(type, formatter)` matches the exact runtime type first, then the first matching supertype in registration
  order; primitive tokens match their wrapper classes.

### Printing to a Stream

```java
import io.github.piscescup.pcommon.dump.Dump;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

var buffer = new ByteArrayOutputStream();
try (var out = new PrintStream(buffer, true, StandardCharsets.UTF_8)) {
    Dump.of("hello").printTo(out);
}
```

- `printTo(PrintStream)` writes `toPlainText()` followed by a line separator without closing the caller-owned stream.

## Package Overview

| Package | Key Types | Purpose |
| --- | --- | --- |
| `io.github.piscescup.pcommon.dump` | `Dump`, `Dump.Builder`, `DumpIgnore`, `DumpName` | Bounded object snapshot capture, property filtering/labeling, and multi-format rendering |
