# pcommon-lang

Core Java 25 building blocks: immutable ranges, pairs and fixed-arity tuple entries, natural/numeric comparators,
reflection and generic type capture, meta-annotation lookup, enum/number/exception/OS helpers, and fail-fast validation.

## Features

- **Intervals (`range`)**: Immutable `Range<T>` with `BoundType` (`OPEN` / `CLOSED`), natural or custom `Comparator`
  ordering, set operations (`contains`, `containsRange`, `overlaps`, `intersection`, `span`), and discrete
  integer-domain awareness.
- **Comparators (`compare`)**: `CommonComparators` (`NATURAL_STRING`, `NATURAL_STRING_IGNORE_CASE`, `STRING_LENGTH`,
  `NUMBER`) and null-safe `ObjectComparison`.
- **Pairs & Entries (`pair`, `entry`)**: `ImmutablePair`, `MutablePair`, and fixed-arity records `BinEntry`..`QuinEntry`
  for composite keys and multi-value returns.
- **Fail-fast validation (`validation`)**: `NullValidation`, `ArgumentValidation`, and `StateValidation` with lazy
  message suppliers and range checks.
- **Reflection, generics, properties & annotations (`reflect`, `type`, `annotation`)**: `TypeReference<T>`, `TypeUtils`,
  `FieldUtils`, `MethodUtils`, `ClassUtils`, `PropertyUtils`/`Property`, reusable `AccessorRef` (`FieldRef`/`MethodRef`)
  with explicit `AccessPolicy`, and breadth-first meta-annotation lookup in `AnnotationUtils`.
- **Everyday JDK helpers (`enums`, `exception`, `number`, `system`)**: `EnumUtils`, cycle-safe `ExceptionUtils`,
  `OptionalInt`/`OptionalLong` parsing and exact `BigDecimal` conversion in `NumberUtils`, and `OperatingSystem`
  detection.

## Installation

> Version `1.0.0` targets **JDK 25**. To build from source, run `mvn clean install` from the
> repository root to install the parent POM and modules into your local Maven repository.

### Maven

```xml
<dependency>
    <groupId>io.github.piscescup</groupId>
    <artifactId>pcommon-lang</artifactId>
    <version>1.0.0</version>
</dependency>
```

### Gradle (Kotlin DSL)

```kotlin
implementation("io.github.piscescup:pcommon-lang:1.0.0")
```

To include every `pcommon` module at once, depend on `io.github.piscescup:pcommon-lib` instead.

## Dependencies

- **Project modules**: None (leaf module).
- **Third-party runtime dependencies**: None.
- **Compile-time only (`provided`)**: `org.jetbrains:annotations` (not required at runtime).

## Quick Start

Model intervals, validate arguments, and sort version strings naturally without external dependencies:

```java
import io.github.piscescup.pcommon.lang.compare.CommonComparators;
import io.github.piscescup.pcommon.lang.range.Range;
import io.github.piscescup.pcommon.lang.validation.ArgumentValidation;
import java.util.List;

var businessHours = Range.closedOpen(9, 17);
ArgumentValidation.requiresInRange(10, businessHours, "Booking hour out of range");

List<String> versions = List.of("v2.11", "v2.3", "v10.0", "v2.0")
        .stream()
        .sorted(CommonComparators.NATURAL_STRING)
        .toList();
// ["v2.0", "v2.3", "v2.11", "v10.0"]
```

## Examples

### Ranges (`Range` & `BoundType`)

```java
import io.github.piscescup.pcommon.lang.range.BoundType;
import io.github.piscescup.pcommon.lang.range.Range;
import java.util.Comparator;

var morning = Range.closedOpen(9, 12);         // [9, 12)
morning.contains(9);                           // true
morning.contains(12);                          // false
morning.contains(null);                        // false (never throws NPE)

var overlap = morning.intersection(Range.closed(11, 15)); // [11, 12)
var spanned = morning.span(Range.closed(14, 17));         // [9, 17]
boolean touches = morning.overlaps(Range.closedOpen(12, 14)); // false

// One-sided and explicit bound factories
var nonNegative = Range.atLeast(0);            // [0, +∞)
var strictUnit = Range.of(0.0, BoundType.OPEN, 1.0, BoundType.CLOSED); // (0.0, 1.0]

// Discrete integer awareness under natural ordering
Range.open(1, 2).isEmpty();                    // true
Range.closed(2, 3).containsRange(Range.open(1, 4)); // true

// Custom comparator (reuse the same Comparator instance across binary operations)
Comparator<String> ci = String.CASE_INSENSITIVE_ORDER;
var aToM = Range.closed("a", "m", ci);
aToM.contains("Hello");                        // true
```

- Equal endpoints with any open bound (such as `Range.closedOpen(5, 5)`) produce `Range.empty()` instead of throwing;
  `lower > upper` throws `IllegalArgumentException`.
- Binary operations (`containsRange`, `overlaps`, `intersection`, `span`) require equal comparators (except with
  `Range.empty()` or `Range.all()`, which interoperate with any ordering). Reuse a single `Comparator` instance rather
  than creating inline lambdas twice.
- Calling `getLowerEndpoint()` / `getUpperEndpoint()` on an unbounded side or `Range.empty()` throws
  `IllegalStateException`.

### Comparators (`CommonComparators` & `ObjectComparison`)

```java
import io.github.piscescup.pcommon.lang.compare.CommonComparators;
import io.github.piscescup.pcommon.lang.compare.ObjectComparison;
import java.math.BigDecimal;
import java.util.List;

// Natural string order handles arbitrarily large unsigned digit runs without overflow
var files = List.of("item10.txt", "item2.txt", "item02.txt").stream()
        .sorted(CommonComparators.NATURAL_STRING)
        .toList();
// ["item2.txt", "item02.txt", "item10.txt"]

// Code-point length (not UTF-16 char length)
CommonComparators.STRING_LENGTH.compare("🚀", "ab"); // < 0 (1 code point vs 2)

// Cross-type numeric comparison: null < -Infinity < finite < +Infinity < NaN
CommonComparators.NUMBER.compare(0.1f, new BigDecimal("0.10")); // 0
CommonComparators.NUMBER.compare(Long.MAX_VALUE, BigDecimal.valueOf(Long.MAX_VALUE)); // 0

// Null-safe comparison with optional comparator
ObjectComparison.compare(null, "a");                             // -1
ObjectComparison.compare("a", "B", String.CASE_INSENSITIVE_ORDER); // < 0
```

- All `CommonComparators` constants sort `null` first. `NUMBER` reads each `DoubleAdder` or `DoubleAccumulator` once per
  comparison and orders negative infinity, finite values, positive infinity and NaN in that order. Keep inputs stable
  while sorting.
- `CommonComparators.NATURAL_STRING_IGNORE_CASE` uses locale-independent Unicode code-point case folding; chain
  `.thenComparing(...)` if you want deterministic tie-breaking between strings differing only in case.

### Pairs & Fixed-Arity Entries

```java
import io.github.piscescup.pcommon.lang.entry.TriEntry;
import io.github.piscescup.pcommon.lang.pair.ImmutablePair;
import io.github.piscescup.pcommon.lang.pair.MutablePair;
import io.github.piscescup.pcommon.lang.pair.Pair;
import java.util.Map;

Pair<String, Integer> pair = Pair.of("retries", 3);
Pair<String, String> formatted = pair.mapped(String::toUpperCase, n -> n + "x");
// ImmutablePair with left="RETRIES", right="3x"

String label = pair.apply((k, v) -> k + "=" + v); // "retries=3"
Map.Entry<String, Integer> entry = pair.toMapEntry(); // immutable snapshot

// MutablePair compares equal to ImmutablePair with the same components
MutablePair<String, Integer> mutable = MutablePair.of("retries", 3);
boolean same = pair.equals(mutable); // true
mutable.setRight(5);

// Fixed-arity tuple records (BinEntry, TriEntry, QuadEntry, QuinEntry)
var key = new TriEntry<>("us-east", "orders", 2026);
key.arity();  // 3
key.toList(); // ["us-east", "orders", 2026]
```

- `BinEntry` through `QuinEntry` preserve null components in their unmodifiable `toList()` results.
- `Pair.mapped*` always returns a new `ImmutablePair`, even when invoked on a `MutablePair`.
- `Pair.compareTo` compares lexicographically (left then right, `null` first) via `ObjectComparison`. Avoid mutating a
  `MutablePair` while it is stored in a `Set` or used as a `Map` key.

### Fail-Fast Validation

```java
import io.github.piscescup.pcommon.lang.range.Range;
import io.github.piscescup.pcommon.lang.validation.ArgumentValidation;
import io.github.piscescup.pcommon.lang.validation.NullValidation;
import io.github.piscescup.pcommon.lang.validation.StateValidation;
import java.util.List;

// Null checks and fallbacks (NullPointerException)
String host = NullValidation.requireNonNullOrElse(System.getenv("APP_HOST"), "localhost");
List<String> tags = List.of("api", "v1");
NullValidation.requireAllNonNull(tags, "Tags must not contain null");

// Argument checks (IllegalArgumentException)
ArgumentValidation.requiresNotBlank(host, "Host must not be blank");
ArgumentValidation.requiresPositive(8080, () -> "Port must be positive");
ArgumentValidation.requiresInClosedRange(8080, 1, 65535);
ArgumentValidation.requiresInRange(0.75, Range.closed(0.0, 1.0));

// State checks (IllegalStateException or custom RuntimeException)
boolean connected = true;
StateValidation.checkState(connected, "Client %s is not connected", host);
```

- Message and exception `Supplier`s are evaluated lazily only when a check fails.
- `ArgumentValidation.requiresInRange(int/long, minInclusive, maxExclusive)` uses a half-open `[min, max)` interval,
  whereas `requiresInClosedRange` uses a closed `[min, max]` interval.

### Generics, Reflection & Meta-Annotations

```java
import io.github.piscescup.pcommon.lang.annotation.AnnotationUtils;
import io.github.piscescup.pcommon.lang.reflect.FieldUtils;
import io.github.piscescup.pcommon.lang.reflect.MethodUtils;
import io.github.piscescup.pcommon.lang.reflect.TypeReference;
import io.github.piscescup.pcommon.lang.type.TypeUtils;
import java.lang.reflect.Field;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;

// Capture parameterized types at runtime (rejects unresolved type variables)
var ref = new TypeReference<Map<String, List<Integer>>>() {};
Type genericType = ref.getType();      // java.util.Map<java.lang.String, java.util.List<java.lang.Integer>>
Class<?> rawType = ref.getRawType();   // interface java.util.Map
boolean resolved = TypeUtils.isResolved(genericType); // true

// Inspect fields across the class hierarchy (most-derived first; does not alter accessibility)
List<Field> instanceFields = FieldUtils.getInstanceFields(String.class);
var valueField = FieldUtils.findField(String.class, "value");

// Null-safe method modifier checks
boolean isPubStatic = MethodUtils.isPublicStatic(
        String.class.getMethod("valueOf", int.class)); // true

// Breadth-first meta-annotation lookup (closest match first, cycle-safe)
var deprecated = AnnotationUtils.findAnnotation(String.class, Deprecated.class);
```

- `ClassUtils.getClass` and `getComponentType` return runtime types as `Class<? extends T>`. A `Number[]` reference can
  hold an `Integer[]`.
- `AnnotationUtils` searches both a repeatable annotation's container and any repeated annotation type present in it,
  including inherited annotations.
- `TypeReference` requires the direct subclass to specify a fully resolved type (no unresolved `TypeVariable`s).
- `FieldUtils.findField` walks superclasses only (not interfaces) and never calls `setAccessible(true)`.

### Properties & Reusable Accessors (`PropertyUtils` & `AccessorRef`)

```java
import io.github.piscescup.pcommon.lang.reflect.Accessor;
import io.github.piscescup.pcommon.lang.reflect.AccessorRef;
import io.github.piscescup.pcommon.lang.reflect.Property;
import io.github.piscescup.pcommon.lang.reflect.PropertyUtils;
import java.util.List;
import java.util.function.Supplier;

record User(String name, int age) {}

// Discover readable properties in declaration order for records
List<Property<User, ?>> properties = PropertyUtils.getReadableProperties(User.class);
Property<User, ?> nameProp = PropertyUtils.findProperty(User.class, "name").orElseThrow();
Object name = nameProp.get(new User("Alice", 25)); // "Alice"

// Resolve a reusable method or field accessor once
Accessor<String, Integer> length = AccessorRef.method("length").resolve(String.class, int.class);
int size = length.get("Alice"); // 5

Supplier<Integer> maxInt = AccessorRef.field("MAX_VALUE").resolveStatic(Integer.class, Integer.class);
int max = maxInt.get(); // Integer.MAX_VALUE
```

- Property discovery ranks record components first, then zero-arg primitive-boolean `isXxx()`, zero-arg `getXxx()`, and
  finally public instance fields. Initial acronyms are preserved (`getURL()` yields `"URL"`).
- Lookup defaults to `AccessPolicy.PUBLIC`. In a named module, an unqualified `exports` of the package containing a
  public record or bean is sufficient to read its public properties. No reverse `--add-reads` option is needed.
  A public interface can supply a getter on a non-public implementation, including entries returned by `Map.entry`.
- Pass `AccessPolicy.DECLARED` explicitly for local or non-public types and non-public declarations permitted by the
  declaring module. Caller-sensitive methods such as `MethodHandles.lookup()` are rejected at resolution time.
- A checked getter failure is reported as `AccessorReadException`, a subtype of `IllegalStateException`. Its cause
  is the original failure. Unchecked exceptions and errors propagate unchanged.

### Enums, Exceptions, Numbers & Operating System

```java
import io.github.piscescup.pcommon.lang.enums.EnumUtils;
import io.github.piscescup.pcommon.lang.exception.ExceptionUtils;
import io.github.piscescup.pcommon.lang.number.NumberUtils;
import io.github.piscescup.pcommon.lang.system.OperatingSystem;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.DayOfWeek;

// Safe enum lookups
EnumUtils.findByName(DayOfWeek.class, "MONDAY");             // Optional[MONDAY]
EnumUtils.findByNameIgnoreCase(DayOfWeek.class, "friday");   // Optional[FRIDAY]
EnumUtils.findByOrdinal(DayOfWeek.class, 99);                // Optional.empty()

// Cycle-safe cause inspection
Throwable wrapped = new RuntimeException("top", new IOException("disk full"));
Throwable root = ExceptionUtils.getRootCause(wrapped);       // IOException("disk full")
var ioCause = ExceptionUtils.findCause(wrapped, IOException.class); // Optional[IOException]
var chain = ExceptionUtils.getCauseChain(wrapped);           // [RuntimeException, IOException]

// Exception-free integer parsing & decimal conversion
int port = NumberUtils.parseInt("8080").orElse(80);          // 8080
var hex = NumberUtils.parseLong("ff", 16);                   // OptionalLong[255]
BigDecimal exact = NumberUtils.toBigDecimal(0.25d);          // 0.25

// OS classification
OperatingSystem current = OperatingSystem.current();
OperatingSystem parsed = OperatingSystem.fromName("Mac OS X"); // OperatingSystem.MACOS
```

- Pass an enum declaration to `EnumUtils`. Use `constant.getDeclaringClass()` for a constant with a class body. Invalid
  classes throw `IllegalArgumentException`. A missing constant in a valid enum yields `Optional.empty()`.
- `NumberUtils.parseInt` and `parseLong` validate `radix` in `[2, 36]` eagerly (throwing `IllegalArgumentException`)
  even when `text` is `null`.
- `ExceptionUtils` tracks visited throwables by identity so self-referential cause chains terminate safely.

## Package Overview

| Package                                       | Key Types                                                  | Purpose                                                              |
|-----------------------------------------------|------------------------------------------------------------|----------------------------------------------------------------------|
| `io.github.piscescup.pcommon.lang.range`      | `Range`, `BoundType`                                       | Immutable intervals and interval algebra                             |
| `io.github.piscescup.pcommon.lang.compare`    | `CommonComparators`, `ObjectComparison`                    | Natural string, code-point length, numeric, and null-safe comparison |
| `io.github.piscescup.pcommon.lang.pair`       | `Pair`, `AbstractPair`, `ImmutablePair`, `MutablePair`     | Two-element value containers with functional transforms              |
| `io.github.piscescup.pcommon.lang.entry`      | `Entry`, `BinEntry`, `TriEntry`, `QuadEntry`, `QuinEntry`  | Fixed-arity tuple records (arities 2–5)                              |
| `io.github.piscescup.pcommon.lang.validation` | `NullValidation`, `ArgumentValidation`, `StateValidation`  | Fail-fast precondition and state assertions                          |
| `io.github.piscescup.pcommon.lang.reflect`    | `TypeReference`, `PropertyUtils`, `Property`, `Accessor`, `AccessorRef`, `AccessPolicy`, `FieldRef`, `MethodRef`, `FieldUtils`, `MethodUtils`, `ClassUtils` | Generic type capture, property discovery, accessors, and reflection helpers |
| `io.github.piscescup.pcommon.lang.type`       | `TypeUtils`                                                | Generic `Type` resolution checks and raw-type erasure                |
| `io.github.piscescup.pcommon.lang.annotation` | `AnnotationUtils`                                          | Breadth-first direct and meta-annotation search                      |
| `io.github.piscescup.pcommon.lang.enums`      | `EnumUtils`                                                | Safe enum lookup by exact/case-insensitive name or ordinal           |
| `io.github.piscescup.pcommon.lang.exception`  | `ExceptionUtils`                                           | Cycle-safe cause chains, root cause, and typed cause search          |
| `io.github.piscescup.pcommon.lang.number`     | `NumberUtils`                                              | `OptionalInt`/`OptionalLong` parsing and `BigDecimal` conversion     |
| `io.github.piscescup.pcommon.lang.system`     | `OperatingSystem`                                          | Current OS detection and `os.name` classification                    |
