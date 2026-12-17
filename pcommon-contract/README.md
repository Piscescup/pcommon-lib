# pcommon-contract

Lightweight, zero-dependency behavioral contracts for builders, state snapshots, directed comparisons, differences, and
statistics providers in Java 25.

## Features

- **Composable builders**: `Builder<T>` with lazy `map` and `zip` combinators, primitive specializations `IntBuilder`,
  `LongBuilder`, and `DoubleBuilder` (with `.boxed()`), and `IllegalBuilderConfigurationException`.
- **Snapshots & directed diffs**: `Snapshotable<S, E>` for capturing independent state and `Diffable<T, D>` for
  computing directed transitions from a baseline (`before`) to a newer state (`after`).
- **Differences** group elements into `created()`, `modified()`, and `deleted()` collections. `Difference<T>` provides
  `isEmpty()`, `hasChanges()`, and `long size()`.
- **Statistics providers**: `StatisticsProvider<S, E>` unifying live queries and captured snapshots behind a single
  functional interface.

## Installation

> The current development version is `1.0.0-SNAPSHOT` and targets **JDK 25**. Run `mvn clean install` from the
> repository root first to install the parent POM and modules into your local Maven repository.

### Maven

```xml
<dependency>
    <groupId>io.github.piscescup</groupId>
    <artifactId>pcommon-contract</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

### Gradle (Kotlin DSL)

```kotlin
implementation("io.github.piscescup:pcommon-contract:1.0.0-SNAPSHOT")
```

To include every `pcommon` module at once, depend on `io.github.piscescup:pcommon-lib` instead.

## Dependencies

- **Project modules**: None (leaf module).
- **Third-party runtime dependencies**: None.
- **Compile-time only (`provided`)**: `org.jetbrains:annotations` (not required at runtime).

## Quick Start

Compose two independent builders lazily into a combined product:

```java
import io.github.piscescup.pcommon.contract.Builder;

Builder<String> host = () -> "localhost";
Builder<Integer> port = () -> 8080;

Builder<String> endpoint = host.zip(port, (h, p) -> h + ":" + p);
String value = endpoint.build(); // "localhost:8080"
```

## Examples

### Composing Reference and Primitive Builders

```java
import io.github.piscescup.pcommon.contract.Builder;
import io.github.piscescup.pcommon.contract.IntBuilder;
import io.github.piscescup.pcommon.contract.exception.IllegalBuilderConfigurationException;
import java.net.URI;

final class ServerConfigBuilder implements Builder<String> {
    private String host;
    private int port = -1;

    ServerConfigBuilder host(String host) { this.host = host; return this; }
    ServerConfigBuilder port(int port) { this.port = port; return this; }

    @Override
    public String build() {
        if (host == null || host.isBlank()) {
            throw IllegalBuilderConfigurationException.missing("host");
        }
        if (port <= 0) {
            throw new IllegalBuilderConfigurationException("port must be positive");
        }
        return "https://" + host + ":" + port;
    }
}

Builder<URI> uriBuilder = new ServerConfigBuilder()
        .host("api.example.com")
        .port(443)
        .map(URI::create);

URI endpoint = uriBuilder.build(); // https://api.example.com:443

// Primitive builders avoid boxing unless explicitly bridged via boxed()
IntBuilder retries = () -> 3;
int raw = retries.buildAsInt();          // 3 (unboxed)
Builder<Integer> boxed = retries.boxed(); // adapts to Builder<Integer>
```

- `Builder.map(...)` and `Builder.zip(...)` validate arguments eagerly (throwing `NullPointerException`), but evaluate
  the underlying builder(s) lazily on every `build()` call with no caching.
- In `a.zip(b, combiner)`, `a.build()` runs first; if it throws, `b.build()` and `combiner` are not invoked.
- `IllegalBuilderConfigurationException` is an unchecked `RuntimeException`;
  `IllegalBuilderConfigurationException.missing("field")` produces `"Missing required builder configuration: field"`.

### Snapshots, Directed Comparisons, and Differences

```java
import io.github.piscescup.pcommon.contract.Snapshotable;
import io.github.piscescup.pcommon.contract.diff.Diffable;
import io.github.piscescup.pcommon.contract.diff.Difference;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

record KeyDifference<K>(Set<K> created, Set<K> modified, Set<K> deleted) implements Difference<K> {
    KeyDifference {
        created = Set.copyOf(created);
        modified = Set.copyOf(modified);
        deleted = Set.copyOf(deleted);
    }
}

record MapSnapshot(Map<String, String> entries) implements Diffable<MapSnapshot, Difference<String>> {
    MapSnapshot { entries = Map.copyOf(entries); }

    @Override
    public Difference<String> diff(MapSnapshot after) {
        var created = new LinkedHashSet<String>();
        var modified = new LinkedHashSet<String>();
        var deleted = new LinkedHashSet<String>();
        after.entries.forEach((k, v) -> {
            if (!entries.containsKey(k)) created.add(k);
            else if (!Objects.equals(entries.get(k), v)) modified.add(k);
        });
        entries.keySet().stream().filter(k -> !after.entries.containsKey(k)).forEach(deleted::add);
        return new KeyDifference<>(created, modified, deleted);
    }
}

Map<String, String> liveConfig = new HashMap<>(Map.of("port", "8080", "mode", "dev"));
Snapshotable<MapSnapshot, RuntimeException> source = () -> new MapSnapshot(liveConfig);

MapSnapshot before = source.snapshot();
liveConfig.put("port", "9090");
liveConfig.put("tls", "true");
liveConfig.remove("mode");

Difference<String> delta = before.diff(source.snapshot());
delta.created();    // [tls]
delta.modified();   // [port]
delta.deleted();    // [mode]
delta.size();       // 3L
delta.isEmpty();    // false
delta.hasChanges(); // true
```

- Use `RuntimeException` as the `E` type parameter of `Snapshotable<S, E>` when snapshot capture does not throw a
  checked exception (or `IOException`, etc. for I/O-backed sources such as `pcommon-io`'s `FileQuery`).
- In `before.diff(after)`, the receiver is the baseline and the argument is the newer state. `Diffable<T, D>` accepts
  any result type `D`, including the `Difference<String>` above or a numeric delta.
- `Difference<T>` exposes each group as a read-only `Collection<? extends T>`. Implementations decide whether elements
  can repeat, whether the groups overlap, and how they are ordered. The map example uses disjoint sets of keys.
- `Difference.size()` sums the three collection sizes using `long` arithmetic. Each occurrence counts, even when several
  changes have equal values.
- For built-in comparisons, see [pcommon-diff](../pcommon-diff/README.md). Its `DetailedDifference<I, T>` extends
  `Difference<Change<I, T>>` and lets you look up a change by identifier, including both values of a modified entry.

### Statistics Providers

```java
import io.github.piscescup.pcommon.contract.StatisticsProvider;
import java.util.List;
import java.util.LongSummaryStatistics;

List<Long> latenciesMs = List.of(12L, 45L, 18L, 30L);

StatisticsProvider<LongSummaryStatistics, RuntimeException> provider = () ->
        latenciesMs.stream().mapToLong(Long::longValue).summaryStatistics();

LongSummaryStatistics stats = provider.statistics();
stats.getCount();   // 4
stats.getMax();     // 45
stats.getAverage(); // 26.25
```

- `StatisticsProvider<S, E>` lets callers abstract over both live computations (for example, `FileQuery` in
  `pcommon-io`, where `E = IOException`) and pre-captured snapshots (`DirectorySnapshot`, where `E = RuntimeException`).

## Package Overview

| Package                                          | Types                                                                                         | Purpose                                                     |
|--------------------------------------------------|-----------------------------------------------------------------------------------------------|-------------------------------------------------------------|
| `io.github.piscescup.pcommon.contract`           | `Builder`, `IntBuilder`, `LongBuilder`, `DoubleBuilder`, `Snapshotable`, `StatisticsProvider` | Builders, snapshots and statistics                          |
| `io.github.piscescup.pcommon.contract.diff`      | `Diffable`, `Difference`                                                                      | Directed comparisons and changes grouped by kind            |
| `io.github.piscescup.pcommon.contract.exception` | `IllegalBuilderConfigurationException`                                                        | Unchecked exception for invalid or incomplete builder state |
