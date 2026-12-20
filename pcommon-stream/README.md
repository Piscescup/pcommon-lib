# pcommon-stream

Java 25 stream utilities, sequential `Gatherer`s, and parallel-safe `Collector`s for combining, windowing,
deduplicating, ranking, and grouping streams.

## Features

- **Stream constructors & combinators (`StreamUtils`)**: `ofNullable`, infinite `cycle`, 2-to-5-way `zip`, `interleave`,
  `mergeSorted`, and lazy-cached `cartesianProduct` with automatic close propagation across all input streams.
- **Java 25 `Gatherer`s (`MoreGatherers`)**: `distinctBy`, `distinctUntilChanged`, `pairwise`, `withIndex`,
  `mapIndexed`, `filterIndexed`, `chunkBy`, `takeUntil`, `intersperse`, and `collapse`.
- **Parallel-safe `Collector`s (`MoreCollectors`)**: Bounded-heap `topK` and `bottomK` (preserving encounter-order
  tie-breaking even in parallel), single-pass `minMax`, ordered `frequencies`, strict `onlyElement`, and ordered
  `toListMultimap`.

## Installation

> Version `1.0.0` targets **JDK 25**. To build from source, run `mvn clean install` from the
> repository root to install the parent POM and modules into your local Maven repository.

### Maven

```xml
<dependency>
    <groupId>io.github.piscescup</groupId>
    <artifactId>pcommon-stream</artifactId>
    <version>1.0.0</version>
</dependency>
```

### Gradle (Kotlin DSL)

```kotlin
implementation("io.github.piscescup:pcommon-stream:1.0.0")
```

To include every `pcommon` module at once, depend on `io.github.piscescup:pcommon-lib` instead.

## Dependencies

- **Project modules (compile/runtime)**:
    - `io.github.piscescup:pcommon-lang` — `Pair<L, R>` and null validation.
    - `io.github.piscescup:pcommon-function` — `TriFunction`, `QuadFunction`, `QuinFunction` for multi-stream `zip`.
    - `io.github.piscescup:pcommon-collection` — `CollectionUtils.emptyIfNull` used by `StreamUtils.ofNullable`.
- **Third-party runtime dependencies**: None.

## Quick Start

Find the two largest adjacent deltas in a series of readings in a single stream pipeline:

```java
import io.github.piscescup.pcommon.stream.MoreCollectors;
import io.github.piscescup.pcommon.stream.MoreGatherers;
import java.util.List;
import java.util.stream.Stream;

List<Integer> largestGaps = Stream.of(10, 15, 23, 30)
        .gather(MoreGatherers.pairwise((previous, current) -> current - previous))
        .collect(MoreCollectors.topK(2));
// [8, 7]
```

## Examples

### Creating & Combining Streams (`StreamUtils`)

```java
import io.github.piscescup.pcommon.lang.pair.Pair;
import io.github.piscescup.pcommon.stream.StreamUtils;
import java.util.List;
import java.util.stream.Stream;

// Null-safe streaming and infinite cycling over a snapshot
StreamUtils.ofNullable(null).toList();                            // []
StreamUtils.cycle(List.of("a", "b")).limit(5).toList();           // ["a", "b", "a", "b", "a"]

// Multi-stream zip (2 to 5 streams; stops at the shortest stream)
List<String> rows = StreamUtils.zip(
        Stream.of("A", "B"),
        Stream.of(1, 2, 3),
        Stream.of(true, false),
        (label, id, ok) -> label + "#" + id + ":" + ok
).toList();
// ["A#1:true", "B#2:false"]

// Interleave alternating elements, then append the remainder of the longer stream
List<String> mixed = StreamUtils.interleave(Stream.of("a", "b"), Stream.of("1", "2", "3")).toList();
// ["a", "1", "b", "2", "3"]

// Take a prefix without draining the nested stream
var evens = Stream.of(0).flatMap(start -> Stream.iterate(start, n -> n + 2));
try (var merged = StreamUtils.mergeSorted(List.of(evens, Stream.of(1, 3)), Integer::compare)) {
    merged.limit(4).toList(); // [0, 1, 2, 3]
}

// Cartesian product (right stream varies fastest and is cached lazily on the first row)
List<String> grid = StreamUtils.cartesianProduct(
        Stream.of("R1", "R2"),
        Stream.of("C1", "C2"),
        (r, c) -> r + "-" + c
).toList();
// ["R1-C1", "R1-C2", "R2-C1", "R2-C2"]

// Resource safety: closing the combined stream closes all input streams in argument order
try (Stream<Pair<String, String>> pairs = StreamUtils.zip(Stream.of("x"), Stream.of("y"))) {
    pairs.toList();
}
```

- All combining methods (`zip`, `interleave`, `mergeSorted`, `cartesianProduct`) require distinct, unconsumed inputs and produce
  sequential `ORDERED` streams.
- Closing the resulting stream closes every input stream in argument order (attaching additional failures as suppressed
  exceptions). Always use try-with-resources when any input stream holds I/O resources.
- `zip` checks exact known sizes before pulling elements, avoiding unnecessary peeks into infinite streams when a
  shorter sized peer ends.
- `mergeSorted` keeps one candidate per sorted input and breaks ties in input order.
- All four combinators traverse inputs of unknown size on demand on virtual threads so a `flatMap` expansion can
  pause between values. Upstream callbacks on these inputs should avoid depending on the caller's thread-local
  state or locks held by the caller. Close the combined stream if you stop an iterator or spliterator early.

### Sequential Gatherers (`MoreGatherers`)

```java
import io.github.piscescup.pcommon.lang.range.Range;
import io.github.piscescup.pcommon.stream.MoreGatherers;
import java.util.List;
import java.util.stream.Stream;

// Deduplicate globally by key, or collapse consecutive equal keys
Stream.of("red", "sky", "blue")
        .gather(MoreGatherers.distinctBy(String::length))
        .toList(); // ["red", "blue"]

Stream.of("a", "a", "b", "a")
        .gather(MoreGatherers.distinctUntilChanged())
        .toList(); // ["a", "b", "a"]

// 0-based indexing: withIndex, mapIndexed, filterIndexed
Stream.of("x", "y", "z")
        .gather(MoreGatherers.filterIndexed((i, v) -> i % 2 == 0))
        .gather(MoreGatherers.mapIndexed((i, v) -> i + ":" + v))
        .toList(); // ["0:x", "1:z"]

// Group adjacent runs sharing a key into unmodifiable chunks
Stream.of("aa", "bb", "c", "dd")
        .gather(MoreGatherers.chunkBy(String::length))
        .toList(); // [["aa", "bb"], ["c"], ["dd"]]

// Inclusive prefix up to and including the first match
Stream.of(1, 2, 3, 4, 5)
        .gather(MoreGatherers.takeUntil(n -> n == 3))
        .toList(); // [1, 2, 3]

// Insert a separator strictly between adjacent elements
Stream.of("a", "b", "c")
        .gather(MoreGatherers.intersperse("-"))
        .toList(); // ["a", "-", "b", "-", "c"]

// Fold adjacent mergeable elements (e.g., sorted overlapping intervals)
List<Range<Integer>> merged = Stream.of(
                Range.closedOpen(9, 12),
                Range.closedOpen(11, 14),
                Range.closedOpen(15, 17))
        .gather(MoreGatherers.collapse(Range::overlaps, Range::span))
        .toList();
// [[9, 14), [15, 17)]
```

- Every gatherer in `MoreGatherers` is created via `Gatherer.ofSequential(...)`: each evaluation gets fresh state,
  executes in strict encounter order even on parallel streams, honors downstream short-circuiting (e.g. `.limit(...)`),
  and supports `null` elements and keys.

### Parallel-Safe Collectors (`MoreCollectors`)

```java
import io.github.piscescup.pcommon.lang.pair.Pair;
import io.github.piscescup.pcommon.stream.MoreCollectors;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

// Top-K and Bottom-K with bounded O(k) memory and encounter-order tie-breaking
List<String> longest = Stream.of("aa", "b", "cc", "ddd")
        .collect(MoreCollectors.topK(2, Comparator.comparingInt(String::length)));
// ["ddd", "aa"] ("aa" beats "cc" because it appeared earlier)

List<Integer> smallest = Stream.of(9, 2, 7, 2, 5).parallel()
        .collect(MoreCollectors.bottomK(3));
// [2, 2, 5]

// Single-pass min and max (retains earliest tie at both extremes)
Optional<Pair<Integer, Integer>> bounds = Stream.of(4, 1, 9, 1, 9)
        .collect(MoreCollectors.minMax());
// Optional[(1, 9)]

// First-occurrence-ordered frequency map (allows null)
Map<String, Long> freq = Stream.of("red", "blue", "red")
        .collect(MoreCollectors.frequencies());
// {red=2, blue=1}

// Strict single-element extraction (throws NoSuchElementException if empty, IllegalArgumentException if >1)
String only = Stream.of("singleton").collect(MoreCollectors.onlyElement());

// Unmodifiable ordered list multimap (supports null keys and values)
Map<Integer, List<String>> byLength = Stream.of("red", "blue", "sky")
        .collect(MoreCollectors.toListMultimap(String::length, String::toUpperCase));
// {3=["RED", "SKY"], 4=["BLUE"]}
```

- All collectors in `MoreCollectors` support both sequential and parallel streams with associative,
  encounter-order-preserving combiners and return unmodifiable shallow snapshots (including nested lists in
  `toListMultimap`).
- The natural-order overloads `topK(k)`, `bottomK(k)`, and `minMax()` reject `null` stream elements (even when `k == 0`
  or the stream has a single element). Use the `Comparator` overloads with `Comparator.nullsFirst(...)` /
  `nullsLast(...)` when nulls are expected.

## Package Overview

| Package                              | Class            | Purpose                                                                                                 |
|--------------------------------------|------------------|---------------------------------------------------------------------------------------------------------|
| `io.github.piscescup.pcommon.stream` | `StreamUtils`    | `ofNullable`, `cycle`, 2–5-way `zip`, `interleave`, `cartesianProduct`                                  |
| `io.github.piscescup.pcommon.stream` | `MoreGatherers`  | Sequential Java 25 `Gatherer`s for deduplication, indexing, chunking, and folding                       |
| `io.github.piscescup.pcommon.stream` | `MoreCollectors` | Parallel-safe collectors for `topK`/`bottomK`, `minMax`, `frequencies`, `onlyElement`, `toListMultimap` |
