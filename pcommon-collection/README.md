# pcommon-collection

Encounter-order-preserving, null-friendly collection transformations, set algebra, and map indexing for Java 25.

## Features

- **Consistent immutability & order**: Every transformation returns an unmodifiable shallow snapshot preserving
  encounter order (`ArrayList`, `LinkedHashSet`, or `LinkedHashMap`), and accepts `null` elements, keys, and values
  unless stated otherwise.
- **Collection helpers (`CollectionUtils`)**: Null-safe `isEmpty`, `emptyIfNull`, single-pass `findFirst`, strict
  `onlyElement`, and ordered `frequencyMap`.
- **List transformations (`ListUtils`)**: `partition`, `zip`, `zipStrict`, `zipLongest`, `unzip`, `distinctBy`,
  `rotate`, and independent `slice`.
- **Set algebra & power sets (`SetUtils`)**: `union`, `intersection`, `difference`, `symmetricDifference`, and lazy O(1)
  -size `powerSet` (up to 30 elements).
- **Map indexing & transforms (`MapUtils`)**: `indexBy` (unique or with `BinaryOperator` merge), `invert`, `mapKeys`,
  `mapValues`, `filterKeys`, and `filterValues`, all enforcing key uniqueness under standard `equals`/`hashCode`.

## Installation

> The current development version is `1.0.0-SNAPSHOT` and targets **JDK 25**. Run `mvn clean install` from the
> repository root first to install the parent POM and modules into your local Maven repository.

### Maven

```xml
<dependency>
    <groupId>io.github.piscescup</groupId>
    <artifactId>pcommon-collection</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

### Gradle (Kotlin DSL)

```kotlin
implementation("io.github.piscescup:pcommon-collection:1.0.0-SNAPSHOT")
```

To include every `pcommon` module at once, depend on `io.github.piscescup:pcommon-lib` instead.

## Dependencies

- **Project modules (compile/runtime)**:
    - `io.github.piscescup:pcommon-lang` — `Pair<L, R>` and null validation.
- **Third-party runtime dependencies**: None.

## Quick Start

Keep the first event per user in original encounter order:

```java
import io.github.piscescup.pcommon.collect.ListUtils;
import java.util.List;

record Event(int userId, String action) {}

var events = List.of(
        new Event(7, "login"),
        new Event(5, "open"),
        new Event(7, "logout")
);

List<Event> firstPerUser = ListUtils.distinctBy(events, Event::userId);
// [Event[userId=7, action=login], Event[userId=5, action=open]]
```

## Examples

### Collection Inspection & Counting (`CollectionUtils`)

```java
import io.github.piscescup.pcommon.collect.CollectionUtils;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;

Collection<String> maybeNull = null;
CollectionUtils.isEmpty(maybeNull);       // true
CollectionUtils.emptyIfNull(maybeNull);   // [] (immutable empty list; non-null inputs return unchanged)

// Short-circuiting single-pass search
var firstLong = CollectionUtils.findFirst(List.of("go", "java", "rust"), s -> s.length() > 3);
// Optional["java"]

// Strict single-element extraction (allows null element; throws if 0 or >1 elements)
String sole = CollectionUtils.onlyElement(List.of("only")); // "only"

// Frequency map preserving first-occurrence order (supports null elements)
Map<String, Long> counts = CollectionUtils.frequencyMap(Arrays.asList("red", null, "blue", "red"));
// {red=2, null=1, blue=1}
```

- `findFirst` throws `NullPointerException` if the first matching element is `null` (because `Optional` cannot hold
  `null`).
- `onlyElement` throws `NoSuchElementException` on an empty iterable and `IllegalArgumentException` if more than one
  element exists (without consuming the second element's value via `next()`).

### List Batching, Zipping, Deduplication & Slicing (`ListUtils`)

```java
import io.github.piscescup.pcommon.collect.ListUtils;
import io.github.piscescup.pcommon.lang.pair.Pair;
import java.util.List;

// Partition into unmodifiable consecutive batches
ListUtils.partition(List.of(1, 2, 3, 4, 5), 2); // [[1, 2], [3, 4], [5]]

// Zip: stop at shorter, require equal length, or pad the shorter side
ListUtils.zip(List.of("a", "b"), List.of(1, 2, 3));                     // [(a, 1), (b, 2)]
ListUtils.zip(List.of(1, 2), List.of(10, 20), Integer::sum);            // [11, 22]
ListUtils.zipStrict(List.of("k1", "k2"), List.of(1, 2));                // [(k1, 1), (k2, 2)]
ListUtils.zipLongest(List.of("a"), List.of(1, 2), "?", 0);              // [(a, 1), (?, 2)]

// Separate pairs back into two unmodifiable lists
Pair<List<String>, List<Integer>> unzipped = ListUtils.unzip(
        List.of(Pair.of("x", 1), Pair.of("y", 2)));
// left=["x", "y"], right=[1, 2]

// Rotate (positive = right, negative = left) and independent half-open slice [from, to)
ListUtils.rotate(List.of("a", "b", "c", "d"), 1); // ["d", "a", "b", "c"]
ListUtils.slice(List.of("a", "b", "c", "d"), 1, 3); // ["b", "c"]
```

- Unlike `List.subList`, `ListUtils.slice` returns an independent copy so changes to the source list do not affect the
  slice and the parent list is not pinned in memory.
- `zipStrict` validates both lists and the mapper before checking for equal lengths.
- In `zipLongest`, fill values occupy missing trailing positions only; existing `null` elements in either input list are
  preserved untouched.

### Set Operations & Lazy Power Sets (`SetUtils`)

```java
import io.github.piscescup.pcommon.collect.SetUtils;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

Set<Integer> left = new LinkedHashSet<>(List.of(1, 2, 3));
Set<Integer> right = new LinkedHashSet<>(List.of(2, 3, 4));

SetUtils.union(left, right);               // [1, 2, 3, 4]
SetUtils.intersection(left, right);        // [2, 3]
SetUtils.difference(left, right);          // [1]
SetUtils.symmetricDifference(left, right); // [1, 4]

// Lazy power set: computes size() and contains() in O(1)/O(|subset|) without materializing all 2^n subsets
Set<Set<String>> subsets = SetUtils.powerSet(new LinkedHashSet<>(List.of("a", "b")));
// [[], [a], [b], [a, b]]
subsets.size();                     // 4
subsets.contains(Set.of("a", "b")); // true
```

- Set operations use standard `equals`/`hashCode` semantics, permit `null` elements, and preserve left-then-right
  encounter order.
- `powerSet` accepts at most 30 elements (`2^30` subsets fit in a positive `int`) and snapshots the input set up front.
  Pass the returned view directly as the second argument of `intersection` or `difference` to test only the candidate
  subsets in the first argument.

### Map Indexing, Inversion & Filtering (`MapUtils`)

```java
import io.github.piscescup.pcommon.collect.MapUtils;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

record User(int id, String role, String name) {}

var users = List.of(
        new User(1, "admin", "Alice"),
        new User(2, "user", "Bob"),
        new User(3, "user", "Carol")
);

// Unique-key indexing (throws IllegalArgumentException on duplicate keys)
Map<Integer, User> byId = MapUtils.indexBy(users, User::id);

// Merging duplicates while preserving first-seen key order
Map<String, User> latestByRole = MapUtils.indexBy(users, User::role, (existing, replacement) -> replacement);
// {"admin"=Alice, "user"=Carol}

// Invert bijective maps, remap keys/values, and filter entries
Map<String, Integer> ports = new LinkedHashMap<>();
ports.put("http", 80);
ports.put("https", 443);

Map<Integer, String> byPort = MapUtils.invert(ports);                     // {80=http, 443=https}
Map<String, Integer> upperKeys = MapUtils.mapKeys(ports, String::toUpperCase); // {HTTP=80, HTTPS=443}
Map<String, String> labels = MapUtils.mapValues(ports, p -> ":" + p);     // {http=:80, https=:443}
Map<String, Integer> privileged = MapUtils.filterValues(ports, p -> p < 100); // {http=80}
Map<String, Integer> secureOnly = MapUtils.filterKeys(ports, k -> k.endsWith("s")); // {https=443}
```

- All `MapUtils` methods return unmodifiable `LinkedHashMap` snapshots allowing `null` keys and `null` values.
- `indexBy` (2-arg), `invert`, and `mapKeys` throw `IllegalArgumentException` on key collisions.

## Package Overview

| Package                               | Class             | Purpose                                                                       |
|---------------------------------------|-------------------|-------------------------------------------------------------------------------|
| `io.github.piscescup.pcommon.collect` | `CollectionUtils` | Null-safe emptiness checks, `findFirst`, `onlyElement`, `frequencyMap`        |
| `io.github.piscescup.pcommon.collect` | `ListUtils`       | `partition`, `zip*`, `unzip`, `distinctBy`, `rotate`, `slice`                 |
| `io.github.piscescup.pcommon.collect` | `SetUtils`        | `union`, `intersection`, `difference`, `symmetricDifference`, lazy `powerSet` |
| `io.github.piscescup.pcommon.collect` | `MapUtils`        | `indexBy`, `invert`, `mapKeys`, `mapValues`, `filterKeys`, `filterValues`     |
