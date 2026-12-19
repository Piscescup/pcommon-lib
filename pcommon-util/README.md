# pcommon-util

Everyday Java 25 utilities covering full-primitive array manipulation, fluent multi-field comparison builders,
exception-aware `Try<T>` results, failable pair transforms, mutable counters, and null-safe string checks.

## Features

- **Exception-aware results (`result.Try`)**: Sealed `Try<T>` (`Success` / `Failure`) with `of`, `run`, `map`,
  `flatMap`, `recover`, `recoverWith`, `onSuccess`, `onFailure`, `getOrElse`, `getOrThrow`, and `toOptional`.
- **Comprehensive array utilities (`ArrayUtils`)**: Overloaded across `T[]` and all 8 primitive arrays (`boolean`,
  `byte`, `short`, `char`, `int`, `long`, `float`, `double`) for emptiness checks, cloning, appending, inserting,
  searching (`indexOf`, `indexesOf`, `contains`), and element/index/multiset removal.
- **Fluent comparison builder (`CompareUtils.CompareBuilder`)**: Implements `IntBuilder` for short-circuiting
  lexicographical comparisons across primitives, primitive and reference arrays, `Comparable` objects, and custom
  `Comparator`s.
- **Counters (`counter`)**: Common `Counter` interface with single-threaded `SimpleCounter` and thread-safe
  `AtomicCounter` (both extending `Number` and supporting `reset()`).
- **Failable pair operations (`PairUtils`)**: Checked-exception-propagating `mapped*OrThrow`, `apply*OrThrow`, and
  `acceptOrThrow` helpers for `Pair<L, R>`.
- **Null-safe string helpers (`StringUtils`)**: Common constants and null-safe `isEmpty`, `isBlank`, `trim*`, `length`,
  and `isAllUpper`.

## Installation

> Version `1.0.0` targets **JDK 25**. To build from source, run `mvn clean install` from the
> repository root to install the parent POM and modules into your local Maven repository.

### Maven

```xml
<dependency>
    <groupId>io.github.piscescup</groupId>
    <artifactId>pcommon-util</artifactId>
    <version>1.0.0</version>
</dependency>
```

### Gradle (Kotlin DSL)

```kotlin
implementation("io.github.piscescup:pcommon-util:1.0.0")
```

To include every `pcommon` module at once, depend on `io.github.piscescup:pcommon-lib` instead.

## Dependencies

- **Project modules (compile/runtime)**:
    - `io.github.piscescup:pcommon-lang` — `Pair`, `ObjectComparison`, `ClassUtils`, validation.
    - `io.github.piscescup:pcommon-contract` — `IntBuilder` (implemented by `CompareUtils.CompareBuilder`).
    - `io.github.piscescup:pcommon-function` — `Failable*` interfaces used by `Try` and `PairUtils`.
- **Third-party runtime dependencies**: None.
- **Compile-time only (`provided`)**: `org.jetbrains:annotations` (not required at runtime).

## Quick Start

Parse and validate input while capturing failures as values with `Try<T>`:

```java
import io.github.piscescup.pcommon.util.result.Try;

int port = Try.of(() -> Integer.parseInt("not-a-port"))
        .recover(ex -> 8080)
        .getOrElse(80);
// 8080
```

## Examples

### Exception-Aware Results (`Try<T>`)

```java
import io.github.piscescup.pcommon.util.result.Try;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

Try<Integer> parsedPort = Try.of(() -> Files.readString(Path.of("config/port.txt")))
        .map(String::trim)
        .map(Integer::parseInt)
        .onFailure(ex -> System.err.println("Falling back: " + ex.getMessage()));

int port = parsedPort.getOrElse(8080);
Optional<Integer> maybePort = parsedPort.toOptional();

// Pattern matching over the sealed hierarchy
String summary = switch (parsedPort) {
    case Try.Success<Integer>(var value) -> "Port=" + value;
    case Try.Failure<Integer>(var cause) -> "Failed: " + cause.getClass().getSimpleName();
};

// Side-effecting operation without a return value
Try<Void> deleted = Try.run(() -> Files.deleteIfExists(Path.of("tmp.lock")));

// Recover with another Try
Try<String> content = Try.of(() -> Files.readString(Path.of("primary.conf")))
        .recoverWith(err -> Try.of(() -> Files.readString(Path.of("fallback.conf"))));
```

- `Try` catches `Exception` and lets `Error` propagate immediately; if `InterruptedException` is caught, the current
  thread's interrupt status is automatically restored.
- `Success(null)` is permitted (`getOrElse` returns `null` rather than the fallback, while `toOptional()` returns
  `Optional.empty()`). Returning `null` from `flatMap` or `recoverWith` is captured as `Failure(NullPointerException)`.
- All callback arguments are checked for `null` eagerly, even when the current branch is skipped.

### Array Operations (`ArrayUtils`)

```java
import io.github.piscescup.pcommon.util.ArrayUtils;
import java.util.BitSet;

int[] numbers = {10, 20, 30, 20, 40};
Integer[] boxed = ArrayUtils.newInstance(int.class, 3);      // [null, null, null]
int[][] matrix = ArrayUtils.newInstance(int[].class, 2);    // two int[] slots

// Non-mutating additions and insertions
int[] appended = ArrayUtils.add(numbers, 50);               // [10, 20, 30, 20, 40, 50]
int[] prepended = ArrayUtils.addToFirst(numbers, 5);        // [5, 10, 20, 30, 20, 40]
int[] inserted = ArrayUtils.insert(numbers, 2, 25, 26);     // [10, 20, 25, 26, 30, 20, 40]
int[] merged = ArrayUtils.addAll(new int[]{1, 2}, 3, 4);    // [1, 2, 3, 4]
String[] pair = ArrayUtils.append(new String[0], "a", "b");
String[] joined = ArrayUtils.addAll(pair, new String[]{"c"}); // ["a", "b", "c"]
int[] range = ArrayUtils.arraycopy(numbers, 0, 1, 2, int[]::new); // [0, 10, 20]

// Searching
int first = ArrayUtils.indexOf(numbers, 20);                // 1
BitSet all = ArrayUtils.indexesOf(numbers, 20);             // {1, 3}
boolean has30 = ArrayUtils.contains(numbers, 30);           // true

// Removals (single, by index, all occurrences, or multiset)
int[] withoutIdx = ArrayUtils.removeByIndex(numbers, 0);    // [20, 30, 20, 40]
int[] withoutFirst = ArrayUtils.removeElement(numbers, 20); // [10, 30, 20, 40]
int[] withoutAll = ArrayUtils.removeAllAppearance(numbers, 20); // [10, 30, 40]
int[] multiset = ArrayUtils.removeElements(numbers, 20, 40);    // [10, 30, 20]

// Floating-point search/removal follows Float.compare / Double.compare semantics
double[] floats = {Double.NaN, -0.0, +0.0};
ArrayUtils.contains(floats, Double.NaN);                    // true
ArrayUtils.indexOf(floats, +0.0);                           // 2 (-0.0 and +0.0 are distinct)
```

- For reference arrays, `addAll` combines two arrays and uses the first non-null array's runtime type. Use `append` for
  individual elements. Its first array must be non-null and may be empty.
- The length supplied to the `arraycopy` allocator includes the destination offset. Both ranges are checked before
  allocation.
- For `float[]` and `double[]`, value lookup and removal follow boxed wrapper equality (`Float.compare == 0` /
  `Double.compare == 0`): any `NaN` bit patterns match each other, while `+0.0` and `-0.0` are treated as distinct.

### Fluent Comparison Builder (`CompareUtils`)

```java
import io.github.piscescup.pcommon.util.CompareUtils;

record Person(String lastName, String firstName, int age, int[] scores) implements Comparable<Person> {
    @Override
    public int compareTo(Person other) {
        return CompareUtils.createCompareBuilder()
                .compare(this.lastName, other.lastName, String.CASE_INSENSITIVE_ORDER)
                .compare(this.firstName, other.firstName)
                .compareInt(this.age, other.age)
                .compareIntArray(this.scores, other.scores)
                .buildAsInt(); // or .executeCompare()
    }
}
```

- Comparisons short-circuit as soon as a non-zero difference is found.
- `CompareBuilder` implements `IntBuilder`, so it can also be passed wherever a `pcommon-contract` builder is expected.
- `compare(a, b, comparator)` accepts objects without natural ordering. Object comparisons delegate to
  `ObjectComparison.compare` and sort null first.
- `compareObjectArray(a, b)` compares elements lexicographically in natural order. Pass an element comparator as the
  third argument to customize ordering and the handling of null elements.

### Mutable Counters (`Counter`, `SimpleCounter`, `AtomicCounter`)

```java
import io.github.piscescup.pcommon.util.counter.AtomicCounter;
import io.github.piscescup.pcommon.util.counter.Counter;
import io.github.piscescup.pcommon.util.counter.SimpleCounter;

// Single-threaded counter (non-thread-safe, backed by plain long)
SimpleCounter processed = SimpleCounter.create(10);
processed.addAndGet(5);     // 15
processed.subtractAndGet(3); // 12
processed.reset();          // back to initial value 10

// Thread-safe atomic counter (backed by AtomicLong)
AtomicCounter active = AtomicCounter.createFor(0L);
active.incrementAndGet();   // 1
active.decrement();         // 0

// Interface-level factory methods (both start at 0)
Counter local = Counter.simple();
Counter shared = Counter.atomic();
```

- `reset()` restores each counter to the initial value supplied at construction.
- Counter updates use wrapping `long` arithmetic. Subtracting one from `Long.MIN_VALUE` yields `Long.MAX_VALUE`.
- Both `SimpleCounter` and `AtomicCounter` extend `java.lang.Number` and implement `Comparable` and `Serializable`.

### Checked-Exception Pair Operations (`PairUtils`)

```java
import io.github.piscescup.pcommon.lang.pair.Pair;
import io.github.piscescup.pcommon.util.PairUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

Pair<Path, Path> files = Pair.of(Path.of("a.txt"), Path.of("b.txt"));
Pair<String, String> contents = PairUtils.mappedOrThrow(files, Files::readString, Files::readString);
int totalLength = PairUtils.applyOrThrow(contents, (a, b) -> a.length() + b.length());
```

- `PairUtils.mappedOrThrow` validates the pair and both mappers up front, evaluates the left mapper first, and skips the
  right mapper if the left throws.

### Null-Safe String Utilities (`StringUtils`)

```java
import io.github.piscescup.pcommon.util.StringUtils;

StringUtils.isEmpty(null);                // true
StringUtils.isBlank(" \t\n ");            // true
StringUtils.trimOrEmpty("  hello  ");     // "hello"
StringUtils.trimOrDefault(null, "N/A");   // "N/A"
StringUtils.length(null);                 // 0
StringUtils.isAllUpper("HTTP2_OK");       // true (at least one letter, all letters uppercase)
StringUtils.isAllUpper(null);             // false
StringUtils.isAllUpper(Character.toString(0x10400)); // true
```

## Package Overview

| Package                                    | Key Types                                                | Purpose                                                                          |
|--------------------------------------------|----------------------------------------------------------|----------------------------------------------------------------------------------|
| `io.github.piscescup.pcommon.util`         | `ArrayUtils`, `CompareUtils`, `PairUtils`, `StringUtils` | Array manipulation, comparison builders, failable pair transforms, string checks |
| `io.github.piscescup.pcommon.util.counter` | `Counter`, `SimpleCounter`, `AtomicCounter`              | Resettable single-threaded and thread-safe `long` counters                       |
| `io.github.piscescup.pcommon.util.result`  | `Try` (`Try.Success`, `Try.Failure`)                     | Sealed functional result type capturing `Exception` failures                     |
