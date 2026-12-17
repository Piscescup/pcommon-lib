# pcommon-lib

Convenience aggregate artifact that pulls in all `pcommon` feature modules via Maven transitive dependencies for
Java 25.

## Features

- **One dependency** brings in `pcommon-lang`, `pcommon-contract`, `pcommon-function`, `pcommon-util`, `pcommon-text`,
  `pcommon-dump`, `pcommon-time`, `pcommon-collection`, `pcommon-diff`, `pcommon-stream`, `pcommon-io`, and `pcommon-config`.
- **No fat-JAR shading**: Each module remains a clean, individual JAR on the classpath. If you only need one area (such
  as text or streams), you can depend on that individual module directly instead.
- **Zero third-party runtime dependencies**: The entire transitive closure relies solely on the JDK 25 standard library.
- **Aggregated documentation & coverage**: Used in the multi-module build to generate aggregated Javadocs (`-Prelease`)
  and the combined JaCoCo coverage report (`-Pcoverage`), and hosts cross-module integration examples
  in [ModuleExamplesTest.java](src/test/java/io/github/piscescup/pcommon/ModuleExamplesTest.java).

## Installation

> The current development version is `1.0.0-SNAPSHOT` and targets **JDK 25**. Run `mvn clean install` from the
> repository root first to install the parent POM and modules into your local Maven repository.

### Maven

```xml
<dependency>
    <groupId>io.github.piscescup</groupId>
    <artifactId>pcommon-lib</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

### Gradle (Kotlin DSL)

```kotlin
implementation("io.github.piscescup:pcommon-lib:1.0.0-SNAPSHOT")
```

## Dependencies

`pcommon-lib` declares compile-scope dependencies on all feature modules and has no third-party runtime dependencies.

| Module                                                | Key Entry Points                                                                                        | Direct `pcommon` Dependencies                            |
|-------------------------------------------------------|---------------------------------------------------------------------------------------------------------|----------------------------------------------------------|
| [pcommon-lang](../pcommon-lang/README.md)             | `Range`, `Pair`, `TypeReference`, `CommonComparators`, validation                                       | None                                                     |
| [pcommon-contract](../pcommon-contract/README.md)     | `Builder`, `Snapshotable`, `Diffable`, `Difference`, `StatisticsProvider`                               | None                                                     |
| [pcommon-function](../pcommon-function/README.md)     | Arity 1–5 functions, primitive specializations, `FailableFunction`, `Memorized`                         | `pcommon-lang`                                           |
| [pcommon-util](../pcommon-util/README.md)             | `Try`, `ArrayUtils`, `CompareUtils`, `Counter`, `PairUtils`, `StringUtils`                              | `pcommon-lang`, `pcommon-contract`, `pcommon-function`   |
| [pcommon-text](../pcommon-text/README.md)             | `Splitter`, `Joiner`, `TextTemplate`, `WildcardMatcher`, `CaseFormat`, `UnicodeUtils`                   | None                                                     |
| [pcommon-time](../pcommon-time/README.md)             | `DateTimeRanges`, `BusinessCalendar`, `WorkSchedule`, `Stopwatch`, `DurationFormatter`                  | `pcommon-lang`                                           |
| [pcommon-collection](../pcommon-collection/README.md) | `CollectionUtils`, `ListUtils`, `SetUtils`, `MapUtils`                                                  | `pcommon-lang`                                           |
| [pcommon-diff](../pcommon-diff/README.md)             | `MapDiff`, `CollectionDiff`, `SetDiff`, `ObjectDiffer`, `MapSnapshot`, `CollectionSnapshot`, `MapPatch` | `pcommon-contract`, `pcommon-collection`                 |
| [pcommon-stream](../pcommon-stream/README.md)         | `StreamUtils`, `MoreGatherers`, `MoreCollectors`                                                        | `pcommon-lang`, `pcommon-function`, `pcommon-collection` |
| [pcommon-io](../pcommon-io/README.md)                 | `FileUtils`, `FileQuery`, `FileWatcher`, `DirectorySynchronizer`, `DataSize`, stream adapters           | `pcommon-lang`, `pcommon-contract`, `pcommon-function`   |
| [pcommon-dump](../pcommon-dump/)                      | `Dump`, `DumpName`, `DumpIgnore`                                                                        | `pcommon-lang`, `pcommon-text`                           |
| [pcommon-config](../pcommon-config/README.md)         | `Config`, `ConfigDefinition`, `ConfigResolution`, `ConfigSource`, `ConfigProperty`, `ConfigOrigin`             | None                                                     |

> `pcommon-benchmarks` is excluded from `pcommon-lib` and is not published; it is enabled locally via `-Pbenchmarks`.

## Quick Start

Combine `pcommon-text`, `pcommon-stream`, and `pcommon-util` to parse comma-separated integers while preserving each
item's 1-based position, raw text, and parse result:

```java
import io.github.piscescup.pcommon.stream.MoreGatherers;
import io.github.piscescup.pcommon.text.split.Splitter;
import io.github.piscescup.pcommon.util.result.Try;
import java.util.List;

record ParsedItem(long position, String text, Try<Integer> result) {}

List<ParsedItem> items = Splitter.on(',')
        .trimResults()
        .splitToStream("80, bad, 443")
        .gather(MoreGatherers.mapIndexed((index, text) ->
                new ParsedItem(index + 1, text, Try.of(() -> Integer.parseInt(text)))))
        .toList();
// Items 1 and 3 hold Success(80) and Success(443); item 2 holds Failure(NumberFormatException)
```

## Examples

### Find the Largest Logs Modified Today (`pcommon-time` + `pcommon-text` + `pcommon-io` + `pcommon-stream`)

```java
import io.github.piscescup.pcommon.io.file.FileInfo;
import io.github.piscescup.pcommon.io.file.FileQuery;
import io.github.piscescup.pcommon.stream.MoreCollectors;
import io.github.piscescup.pcommon.text.match.WildcardMatcher;
import io.github.piscescup.pcommon.time.range.DateTimeRanges;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;

var today = DateTimeRanges.dayOf(LocalDate.of(2026, 12, 15), ZoneId.of("Asia/Shanghai"));

var logs = FileQuery.from(Path.of("logs"))
        .recursive()
        .excludeDirectory("target")
        .filesOnly()
        .filterName(WildcardMatcher.compile("*.log"))
        .modifiedBetween(today);

List<FileInfo> largest;
try (var files = logs.stream()) {
    largest = files.collect(MoreCollectors.topK(10, Comparator.comparing(FileInfo::size)));
}
```

### Checked I/O Pipeline with Fallback (`pcommon-function` + `pcommon-util`)

```java
import io.github.piscescup.pcommon.function.failable.FailableFunction;
import io.github.piscescup.pcommon.util.result.Try;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

Path configDir = Path.of("config");
FailableFunction<String, Path, IOException> locate = configDir::resolve;
var readTrimmed = locate.andThenTry(Files::readString).andThen(String::trim);

int effectivePort = Try.of(() -> readTrimmed.applyOrThrow("port.txt"))
        .map(Integer::parseInt)
        .getOrElse(8080);
```

### Merge Sorted Overlapping Ranges (`pcommon-lang` + `pcommon-stream`)

```java
import io.github.piscescup.pcommon.lang.range.Range;
import io.github.piscescup.pcommon.stream.MoreGatherers;
import java.util.List;
import java.util.stream.Stream;

List<Range<Integer>> merged = Stream.of(
                Range.closedOpen(9, 12),
                Range.closedOpen(11, 14),
                Range.closedOpen(15, 17))
        .gather(MoreGatherers.collapse(Range::overlaps, Range::span))
        .toList();
// [[9, 14), [15, 17)]
```

## Verification & Coverage

Run the cross-module example suite (and all dependent module tests) from the repository root:

```shell
mvn -pl pcommon-lib -am test
```

Generate the aggregated JaCoCo coverage report across all feature modules.

```shell
mvn -Pcoverage clean verify
```

The aggregated HTML report is written to `pcommon-lib/target/site/jacoco-aggregate/index.html`.
