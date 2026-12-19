# pcommon-lib

[![CI](https://github.com/Piscescup/pcommon-lib/actions/workflows/ci.yml/badge.svg)](https://github.com/Piscescup/pcommon-lib/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue)](LICENSE)

A modular Java 25 utility library with zero third-party runtime dependencies. Depend on individual modules (such as `pcommon-text` or `pcommon-stream`) for a minimal footprint, or add `pcommon-lib` to bring in all feature modules at once.

## Features

- **Modular dependencies** let you use `pcommon-lang`, `pcommon-contract`, `pcommon-text` and `pcommon-config` independently. All feature modules and `pcommon-lib` ship explicit JPMS `module-info.java` descriptors. See the table below for dependencies of higher-level modules.
- **Modern Java 25 APIs**: Leverages records, sealed hierarchies (`Try<T>`), Java 25 `Stream.gather(...)` (`MoreGatherers`), and strict `java.time` / NIO.2 semantics.
- **Zero third-party runtime dependencies**: Every published functional module relies solely on the JDK 25 standard library (`org.jetbrains:annotations` is `provided` scope only).
- **Predictable contracts**: Encounter-order-preserving unmodifiable snapshots, explicit null semantics, bounded I/O limits, atomic file staging, and JMH benchmarks verifying performance against JDK baselines.

## Modules & Dependencies

| Module | Key Entry Points | Direct `pcommon` Dependencies |
| --- | --- | --- |
| [pcommon-lang](pcommon-lang/README.md) | `Range`, `Pair`, `TypeReference`, `CommonComparators`, validation | None |
| [pcommon-contract](pcommon-contract/README.md) | `Builder`, `Snapshotable`, `Diffable`, `Difference`, `StatisticsProvider` | None |
| [pcommon-function](pcommon-function/README.md) | Arity 1–5 functions, primitive specializations, `FailableFunction`, `Memorized` | `pcommon-lang` |
| [pcommon-util](pcommon-util/README.md) | `Try`, `ArrayUtils`, `CompareUtils`, `Counter`, `PairUtils`, `StringUtils` | `pcommon-lang`, `pcommon-contract`, `pcommon-function` |
| [pcommon-text](pcommon-text/README.md) | `Splitter`, `Joiner`, `TextTemplate`, `WildcardMatcher`, `CaseFormat`, `UnicodeUtils` | None |
| [pcommon-time](pcommon-time/README.md) | `DateTimeRanges`, `BusinessCalendar`, `WorkSchedule`, `Stopwatch`, `DurationFormatter` | `pcommon-lang` |
| [pcommon-collection](pcommon-collection/README.md) | `CollectionUtils`, `ListUtils`, `SetUtils`, `MapUtils` | `pcommon-lang` |
| [pcommon-diff](pcommon-diff/README.md) | `MapDiff`, `CollectionDiff`, `SetDiff`, `ObjectDiffer`, `MapSnapshot`, `CollectionSnapshot`, `MapPatch` | `pcommon-contract`, `pcommon-collection` |
| [pcommon-stream](pcommon-stream/README.md) | `StreamUtils`, `MoreGatherers`, `MoreCollectors` | `pcommon-lang`, `pcommon-function`, `pcommon-collection` |
| [pcommon-io](pcommon-io/README.md) | `FileUtils`, `FileQuery`, `FileStatistics`, `FileWatcher`, `DirectorySynchronizer`, `DataSize` | `pcommon-lang`, `pcommon-contract`, `pcommon-function` |
| [pcommon-dump](pcommon-dump/README.md) | `Dump`, `DumpName`, `DumpIgnore` | `pcommon-lang`, `pcommon-text` |
| [pcommon-config](pcommon-config/README.md) | `Config`, `ConfigDefinition`, `ConfigResolution`, `ConfigSource`, `ConfigProperty`, `ConfigOrigin` | None |
| [pcommon-lib](pcommon-lib/README.md) | Aggregate dependency pulling in all feature modules | All modules above |
| [pcommon-bom](pcommon-bom/pom.xml) | Aligns versions of feature modules and `pcommon-lib` | None |
| [pcommon-benchmarks](pcommon-benchmarks/README.md) | Local JMH benchmarks (optional `-Pbenchmarks` profile, not published) | `pcommon-collection`, `pcommon-stream`, JMH |

## Installation

Requires **JDK 25** and **Maven 3.9+**. Because the current development version is `1.0.0-SNAPSHOT`, install the parent POM and modules into your local Maven repository first (check `mvn -version` to confirm JDK 25 is active):

```shell
mvn -version
mvn clean install
```

### Maven

Add the aggregate module to pull in all feature JARs transitively, or replace `pcommon-lib` with a single feature module.

```xml
<dependency>
    <groupId>io.github.piscescup</groupId>
    <artifactId>pcommon-lib</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

#### Manage multiple modules with the BOM

Import `pcommon-bom` once in your project's `dependencyManagement`, then declare the modules you need without versions. The BOM adds no JARs to your classpath. Each selected module still brings in its own transitive dependencies.

```xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>io.github.piscescup</groupId>
            <artifactId>pcommon-bom</artifactId>
            <version>1.0.0-SNAPSHOT</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>

<dependencies>
    <dependency>
        <groupId>io.github.piscescup</groupId>
        <artifactId>pcommon-text</artifactId>
    </dependency>
    <dependency>
        <groupId>io.github.piscescup</groupId>
        <artifactId>pcommon-time</artifactId>
    </dependency>
</dependencies>
```

### Gradle (Kotlin DSL)

```kotlin
implementation("io.github.piscescup:pcommon-lib:1.0.0-SNAPSHOT")
```

To select individual modules with the BOM, use Gradle's `platform` support.

```kotlin
implementation(platform("io.github.piscescup:pcommon-bom:1.0.0-SNAPSHOT"))
implementation("io.github.piscescup:pcommon-text")
implementation("io.github.piscescup:pcommon-time")
```

## Quick Start

Find the two largest consecutive deltas in a series of readings using only `pcommon-stream`:

```java
import io.github.piscescup.pcommon.stream.MoreCollectors;
import io.github.piscescup.pcommon.stream.MoreGatherers;
import java.util.stream.Stream;

var gaps = Stream.of(10, 15, 23, 30)
        .gather(MoreGatherers.pairwise((previous, current) -> current - previous))
        .collect(MoreCollectors.topK(2));
// [8, 7]
```

## Examples

All examples below are compiled and verified in [ModuleExamplesTest.java](pcommon-lib/src/test/java/io/github/piscescup/pcommon/ModuleExamplesTest.java). Run `mvn -pl pcommon-lib -am test` from the repository root to execute them alongside dependent module tests. See each module's dedicated README for comprehensive API examples.

### `pcommon-lang` — Check a Booking Window

```java
import io.github.piscescup.pcommon.lang.range.Range;

var morning = Range.closedOpen(9, 12);
morning.contains(9);   // true
morning.contains(12);  // false
```

### `pcommon-contract` — Combine Two Builders

```java
import io.github.piscescup.pcommon.contract.Builder;

Builder<String> host = () -> "localhost";
Builder<Integer> port = () -> 8080;
var endpoint = host.zip(port, (h, p) -> h + ":" + p);
endpoint.build();  // "localhost:8080"
```

### `pcommon-config` — Read and Validate a Port

Handle or declare `IOException` for `build()`. Each build loads one snapshot.

```java
import io.github.piscescup.pcommon.config.Config;
import io.github.piscescup.pcommon.config.ConfigDefinition;
import java.util.Map;

var port = ConfigDefinition.integer("server.port")
    .withDefault(8080)
    .validate(p -> p >= 1 && p <= 65535, "expected a port in 1..65535");
var config = Config.builder()
    .map("local", Map.of(port.key(), "9090"))
    .build();

int value = config.get(port);                    // 9090
config.trace(port.key()).origin().sourceName(); // "local"
```

Use `config.resolve(port)` to inspect a missing or invalid value without throwing.
See [Load a key from several sources](pcommon-config/README.md#load-a-key-from-several-sources)
to combine properties files, classpath resources, environment variables and JVM properties.

### `pcommon-function` — Chain Checked and Ordinary Functions

```java
import io.github.piscescup.pcommon.function.failable.FailableFunction;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

Path directory = Path.of("config");
FailableFunction<String, Path, IOException> locate = directory::resolve;
var read = locate.andThenTry(Files::readString).andThen(String::trim);
```

`read.applyOrThrow("port.txt")` reads `config/port.txt`, trims whitespace, and lets `IOException` propagate cleanly. Use `andThenTry` for failable steps and `andThen` for ordinary callbacks (see [CHANGELOG.md](CHANGELOG.md) for migration notes).

### `pcommon-util` — Provide a Fallback with `Try`

```java
import io.github.piscescup.pcommon.util.result.Try;

Try<Integer> port = Try.of(() -> read.applyOrThrow("port.txt")).map(Integer::parseInt);
int effectivePort = port.getOrElse(8080);
```

### `pcommon-text` — Slice Multi-Code-Point Emoji Safely

```java
import io.github.piscescup.pcommon.text.unicode.UnicodeUtils;

String emoji = UnicodeUtils.substringByGraphemes("A👩‍💻B", 1, 2);  // "👩‍💻"
```

### `pcommon-time` — Compute a Timezone-Aware Day Interval

```java
import io.github.piscescup.pcommon.time.range.DateTimeRanges;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

var day = DateTimeRanges.dayOf(LocalDate.of(2026, 12, 15), ZoneId.of("Asia/Shanghai"));
day.contains(Instant.parse("2026-12-14T16:00:00Z"));  // true  (local midnight)
day.contains(Instant.parse("2026-12-15T16:00:00Z"));  // false (next midnight)
```

### `pcommon-collection` — Keep the First Event per User

```java
import io.github.piscescup.pcommon.collect.ListUtils;
import java.util.List;

record Event(int userId, String action) {}
var events = List.of(new Event(7, "login"), new Event(5, "open"), new Event(7, "logout"));
var first = ListUtils.distinctBy(events, Event::userId);
// Unmodifiable list preserving encounter order: [Event(7, "login"), Event(5, "open")]
```

### `pcommon-stream` — Merge Sorted Overlapping Intervals

```java
import io.github.piscescup.pcommon.lang.range.Range;
import io.github.piscescup.pcommon.stream.MoreGatherers;
import java.util.stream.Stream;

var merged = Stream.of(Range.closedOpen(9, 12), Range.closedOpen(11, 14), Range.closedOpen(15, 17))
        .gather(MoreGatherers.collapse(Range::overlaps, Range::span))
        .toList();
// [[9, 14), [15, 17)]
```

### `pcommon-io` — Atomic Writes, Snapshot Diffs & Sync Previews

```java
import io.github.piscescup.pcommon.contract.diff.Difference;
import io.github.piscescup.pcommon.io.FileUtils;
import io.github.piscescup.pcommon.io.file.FileQuery;
import io.github.piscescup.pcommon.io.size.DataSize;
import io.github.piscescup.pcommon.io.sync.DirectorySynchronizer;
import io.github.piscescup.pcommon.io.sync.SyncOptions;
import java.nio.file.Path;

// Atomic write + byte-limited UTF-8 read (DataSize.parse("1.5 KiB") == 1536, "1.5 KB" == 1500)
Path config = Path.of("config", "app.properties");
FileUtils.writeAtomically(config, "port=8080");
String text = FileUtils.readUtf8(config, DataSize.ofKibibytes(4));

// Snapshot diffing with reusable FileQuery
var configs = FileQuery.from(Path.of("config")).recursive()
        .excludeDirectory("target").filesOnly().extension("yaml");
var before = configs.snapshot();
FileUtils.writeAtomically(configs.root().resolve("app.yaml"), "port: 8080");
Difference<Path> changes = before.diff(configs.snapshot()); // created: [app.yaml]

// Dry-run preview of incremental directory synchronization
var preview = DirectorySynchronizer.sync(
        Path.of("config"), Path.of("backup"),
        SyncOptions.builder().dryRun(true).build());
System.out.println(preview.changes());
```

See [pcommon-io/README.md](pcommon-io/README.md) for stream adapters, file signatures, splitting/merging, watching, and log tailing.

### `pcommon-diff` — Compare Users by ID

```java
import io.github.piscescup.pcommon.diff.CollectionDiff;
import java.util.List;

record User(long id, String name) {}
var before = List.of(new User(1, "Bob"), new User(2, "Tom"));
var after = List.of(new User(1, "Alice"), new User(3, "Sam"));
var diff = CollectionDiff.byKey(before, after, User::id);

diff.created().items();        // [User[id=3, name=Sam]]
var modified = diff.modified().find(1L).orElseThrow();
modified.before();             // User[id=1, name=Bob]
modified.after();              // User[id=1, name=Alice]
diff.deleted().identifiers();  // [2]
```

See the [pcommon-diff examples](pcommon-diff/README.md) to capture mutable values, compare individual fields, filter changes and apply reversible patches with conflict checks.

### Cross-Module — Largest Logs Modified Today & Indexed Error Reporting

```java
import io.github.piscescup.pcommon.io.file.FileInfo;
import io.github.piscescup.pcommon.io.file.FileQuery;
import io.github.piscescup.pcommon.stream.MoreCollectors;
import io.github.piscescup.pcommon.stream.MoreGatherers;
import io.github.piscescup.pcommon.text.match.WildcardMatcher;
import io.github.piscescup.pcommon.text.split.Splitter;
import io.github.piscescup.pcommon.util.result.Try;
import java.nio.file.Path;
import java.util.Comparator;

// Top 10 largest .log files modified within `day`, skipping `target` subtrees
var logs = FileQuery.from(Path.of("logs"))
        .recursive()
        .excludeDirectory("target")
        .filesOnly()
        .filterName(WildcardMatcher.compile("*.log"))
        .modifiedBetween(day);
try (var files = logs.stream()) {
    var largest = files.collect(MoreCollectors.topK(10, Comparator.comparing(FileInfo::size)));
}

// Parse CSV integers while capturing 1-based position, raw text, and errors
record Item(long position, String text, Try<Integer> result) {}
var items = Splitter.on(',').trimResults().splitToStream("80, bad, 443")
        .gather(MoreGatherers.mapIndexed((i, text) ->
                new Item(i + 1, text, Try.of(() -> Integer.parseInt(text)))))
        .toList();
// Item 1 -> Success(80), Item 2 -> Failure(NumberFormatException), Item 3 -> Success(443)
```

## Build, Testing & Performance

| Task | Command (from repository root) |
| --- | --- |
| Build and run all tests | `mvn clean verify` |
| Generate JaCoCo coverage reports | `mvn -Pcoverage clean verify` |
| Build executable JMH benchmark JAR | `mvn -Pbenchmarks -pl pcommon-benchmarks -am clean package` |
| List JMH benchmark methods | `java -jar pcommon-benchmarks/target/benchmarks.jar -l` |

- Aggregated coverage HTML entry point: `pcommon-lib/target/site/jacoco-aggregate/index.html` (per-module reports are under each module's `target/site/jacoco/`).
- [GitHub Actions](.github/workflows/ci.yml) runs on pushes to `main`, pull requests, and manual dispatch—publishing module line/branch coverage summaries, test/HTML artifacts, JMH smoke checks, and unsigned release artifacts.

## Documentation & License

- [JMH Benchmark Guide](pcommon-benchmarks/README.md) — baseline scenarios, parameters, and profiling commands.
- [Changelog](CHANGELOG.md) — notable additions and migration notes.
- [Releasing Guide](RELEASING.md) — local verification, GPG signing, and Maven Central publishing.
- Licensed under the [Apache License 2.0](LICENSE).
