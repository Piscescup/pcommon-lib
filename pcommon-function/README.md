# pcommon-function

Composable multi-arity, mixed object-primitive, primitive-specialized, and exception-aware functional interfaces for
Java 25.

## Features

- **Multi-arity functional interfaces (arities 1–5)**: `Bin*`, `Tri*`, `Quad*`, and `Quin*` variants for `Function`,
  `Consumer`, `Predicate`, and `Operator`, plus `UnaryOperator<T>`.
- **Rich composition helpers**: Per-argument input transformation (`composeX1`..`composeX5`), post-composition
  (`andThen`), partial application, currying (`curried` / `fromCurried`), tupling (`tupled`), argument reversal
  (`reversed`), variance narrowing (`narrow`), and consumer scheduling (`schedule`).
- **Thread-safe memoization**: Built-in `memorized()` and `isMemorized()` backed by `ConcurrentHashMap` and marked by
  `Memorized`.
- **Exception-aware (`failable`) interfaces**: `FailableRunnable`, `FailableSupplier`, `FailableCallable`, and arity 1–5
  `Failable*Function`, `Failable*Consumer`, and `Failable*Predicate`, plus named `FailableFunctions` adapters for
  standard JDK functional interfaces.
- **Primitive and mixed specializations**: 32 `Obj<Primitive>*` interfaces across all 8 Java primitives (`boolean`,
  `byte`, `char`, `short`, `int`, `long`, `float`, `double`) and 191 primitive specializations (`<Primitive>*` and
  `To<Primitive>*`) in `pcommon.function.primitive`.

## Installation

> The current development version is `1.0.0-SNAPSHOT` and targets **JDK 25**. Run `mvn clean install` from the
> repository root first to install the parent POM and modules into your local Maven repository.

### Maven

```xml
<dependency>
    <groupId>io.github.piscescup</groupId>
    <artifactId>pcommon-function</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

### Gradle (Kotlin DSL)

```kotlin
implementation("io.github.piscescup:pcommon-function:1.0.0-SNAPSHOT")
```

To include every `pcommon` module at once, depend on `io.github.piscescup:pcommon-lib` instead.

## Dependencies

- **Project modules (compile/runtime)**:
    - `io.github.piscescup:pcommon-lang` — used for null validation and tuple entry keys (`BinEntry`..`QuinEntry`).
- **Third-party runtime dependencies**: None.
- **Compile-time only (`provided`)**: `org.jetbrains:annotations` (not required at runtime).

## Quick Start

Chain checked and ordinary transformations while letting `IOException` propagate to the caller:

```java
import io.github.piscescup.pcommon.function.failable.FailableFunction;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

Path configDir = Path.of("config");
FailableFunction<String, Path, IOException> locate = configDir::resolve;

FailableFunction<String, Integer, IOException> readPort = locate
        .andThenTry(Files::readString)
        .andThen(String::trim)
        .andThen(Integer::parseInt);

int port = readPort.applyOrThrow("port.txt");
```

## Examples

### Multi-Arity Composition, Partial Application, Currying, and Tupling

```java
import io.github.piscescup.pcommon.function.BinFunction;
import io.github.piscescup.pcommon.function.TriFunction;
import io.github.piscescup.pcommon.lang.entry.TriEntry;
import java.util.function.Function;

TriFunction<String, Integer, Double, String> formatLine =
        (item, qty, unitPrice) -> "%s x%d = %.2f".formatted(item, qty, qty * unitPrice);

// Transform individual arguments before evaluation
TriFunction<String, String, Double, String> fromTextQty =
        formatLine.composeX1(String::trim).composeX2(Integer::parseInt);
String line = fromTextQty.apply("  Coffee  ", "3", 4.50);
// "Coffee x3 = 13.50"

// Partial application binds arguments from left to right (bound arguments must be non-null)
BinFunction<Integer, Double, String> coffeeLine = formatLine.apply("Coffee");
Function<Double, String> threeCoffees = formatLine.apply("Coffee", 3);
threeCoffees.apply(4.50); // "Coffee x3 = 13.50"

// Currying and uncurrying
var curried = formatLine.curried();
String curriedResult = curried.apply("Tea").apply(2).apply(3.25); // "Tea x2 = 6.50"
TriFunction<String, Integer, Double, String> uncurried = TriFunction.fromCurried(curried);

// Tupled form accepts a TriEntry record (available on BinFunction and TriFunction)
Function<TriEntry<String, Integer, Double>, String> tupled = formatLine.tupled();
tupled.apply(new TriEntry<>("Cake", 1, 6.00)); // "Cake x1 = 6.00"

// Reverse argument order: (Double, Integer, String) -> String
var reversed = formatLine.reversed();
reversed.apply(4.50, 2, "Juice"); // "Juice x2 = 9.00"
```

- `BinFunction`, `BinConsumer`, and `BinPredicate` extend `java.util.function.BiFunction`, `BiConsumer`, and
  `BiPredicate` respectively, so they pass directly to JDK APIs.
- Partial application methods (`apply(x1)`, `accept(x1)`, `test(x1)`, etc.) reject `null` bound arguments with
  `NullPointerException`.

### Predicates, Consumers, and Scheduling

```java
import io.github.piscescup.pcommon.function.BinConsumer;
import io.github.piscescup.pcommon.function.QuadPredicate;
import java.util.ArrayList;
import java.util.List;

// 4-argument predicate with logical combinators and partial application
QuadPredicate<String, Integer, Boolean, Double> eligible =
        (region, age, verified, balance) ->
                region.equals("US") && age >= 18 && verified && balance >= 100.0;

QuadPredicate<String, Integer, Boolean, Double> vipOrEligible =
        eligible.or((region, age, verified, balance) -> verified && balance >= 10_000.0);

var checkBalanceForVerifiedAdultUs = vipOrEligible.test("US", 25, true);
boolean ok = checkBalanceForVerifiedAdultUs.test(150.0); // true

// Schedule multiple consumers in sequence
List<String> auditLog = new ArrayList<>();
BinConsumer<String, Integer> recordUser = (user, code) -> auditLog.add("user=" + user);
BinConsumer<String, Integer> recordCode = (user, code) -> auditLog.add("code=" + code);

BinConsumer<String, Integer> pipeline = BinConsumer.schedule(List.of(recordUser, recordCode));
pipeline.accept("alice", 200);
// auditLog: ["user=alice", "code=200"]
```

- `schedule` takes a snapshot in iteration order and rejects null collections or elements immediately. Changing the
  collection later leaves the schedule intact. The callbacks themselves are shared and must be safe for the intended
  usage.

### Memoization (`memorized()`)

```java
import io.github.piscescup.pcommon.function.BinFunction;
import io.github.piscescup.pcommon.function.Memorized;
import java.util.concurrent.atomic.AtomicInteger;

AtomicInteger invocations = new AtomicInteger();
BinFunction<String, Integer, String> expensive = (prefix, id) -> {
    invocations.incrementAndGet();
    return prefix + "-" + id;
};

BinFunction<String, Integer, String> cached = expensive.memorized();
boolean marked = cached.isMemorized(); // true (also: cached instanceof Memorized)

cached.apply("ord", 42); // "ord-42" (computed)
cached.apply("ord", 42); // "ord-42" (cached)
invocations.get();       // 1
```

- Calling `memorized()` on an already-memoized instance returns `this` without double-wrapping.
- The cache is a per-instance unbounded `ConcurrentHashMap`. If the underlying computation throws an exception, nothing
  is stored and the exception propagates.
- Null reference arguments are valid cache keys, including in `UnaryOperator.memorized()`. Null results are retried.
  Recursive calls into the same memoized instance are unsupported.

### Exception-Aware Operations (`failable`)

```java
import io.github.piscescup.pcommon.function.failable.FailableBinConsumer;
import io.github.piscescup.pcommon.function.failable.FailableCallable;
import io.github.piscescup.pcommon.function.failable.FailableFunction;
import io.github.piscescup.pcommon.function.failable.FailableFunctions;
import io.github.piscescup.pcommon.function.failable.FailablePredicate;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

// 1. Mix failable steps (andThenTry) and non-failable steps (andThen / compose)
FailableFunction<Path, String, IOException> readTrimmed =
        FailableFunction.<Path, IOException>identity()
                .andThenTry(Files::readString)
                .andThen(String::trim);

// 2. Chain failable and ordinary multi-argument consumers
FailableBinConsumer<Path, String, IOException> writeFile =
        (path, content) -> Files.writeString(path, content);
FailableBinConsumer<Path, String, IOException> writeAndLog =
        writeFile.andThen((path, content) -> System.out.println("Wrote " + path));

// 3. FailableCallable extends java.util.concurrent.Callable
FailableCallable<String, IOException> loadConfig = () -> readTrimmed.applyOrThrow(Path.of("app.conf"));
String config = loadConfig.call(); // usable directly with ExecutorService.submit(...)

// 4. Combine ordinary and checked predicates and adapt them for a stream
FailablePredicate<Path, IOException> regular = Files::isRegularFile;
var readable = regular.and(Files::isReadable).andTry(file -> Files.size(file) > 0);
var uncheckedRead = FailableFunctions.uncheckedFunction(readTrimmed);
List<String> contents = List.of(Path.of("a.txt"), Path.of("b.txt"))
        .stream()
        .filter(FailableFunctions.uncheckedPredicate(readable))
        .map(uncheckedRead)
        .toList();
```

- Use `andThenTry(...)` when the next step may throw the same checked exception `E`, and `andThen(...)` for ordinary
  non-throwing callbacks.
- Predicates of arities 1–5 use `and`/`or` for ordinary callbacks and `andTry`/`orTry` for failable callbacks. All four
  methods short-circuit.
- Select the adapter by the desired JDK type with `uncheckedFunction`, `uncheckedConsumer`, `uncheckedPredicate`,
  `uncheckedSupplier`, or `uncheckedRunnable`. For example,
  `Function<Path, String> read = FailableFunctions.uncheckedFunction(Files::readString)` works without a cast. Runtime
  exceptions and errors propagate unchanged. Checked failures are wrapped in a `RuntimeException` with the original
  cause.

### Mixed Object-Primitive and Primitive Specializations

```java
import io.github.piscescup.pcommon.function.ObjIntToObjFunction;
import io.github.piscescup.pcommon.function.primitive.IntBinPredicate;
import io.github.piscescup.pcommon.function.primitive.IntTriOperator;
import io.github.piscescup.pcommon.function.primitive.LongBinFunction;
import io.github.piscescup.pcommon.function.primitive.ToByteFunction;
import java.util.function.IntFunction;

// Mixed object + primitive function with partial application
ObjIntToObjFunction<String, String> repeatTag = (tag, count) -> tag.repeat(count);
IntFunction<String> repeatStar = repeatTag.apply("*");
repeatStar.apply(4); // "****"

// Primitive-producing specialization (supports unboxed applyAsByte and null-checked boxedApply)
ToByteFunction<String> firstAsciiByte = s -> (byte) s.charAt(0);
byte b = firstAsciiByte.applyAsByte("A"); // 65

// Multi-arity primitive operator (no boxing)
IntTriOperator clamp = (value, min, max) -> Math.max(min, Math.min(max, value));
int clamped = clamp.applyAsInt(120, 0, 100); // 100
IntBinPredicate ordered = (start, end) -> start <= end;
ordered.test(1, 5); // true
LongBinFunction<String> span = (start, end) -> start + ".." + end;
span.apply(1L, 5L); // "1..5"
```

- `ObjIntConsumer`, `ObjLongConsumer`, and `ObjDoubleConsumer` extend the corresponding
  `java.util.function.Obj*Consumer` interfaces.
- Types in `io.github.piscescup.pcommon.function.primitive` are standalone interfaces and do not extend
  `java.util.function.*` types.

### Type Narrowing (`narrow`)

```java
import io.github.piscescup.pcommon.function.BinFunction;

BinFunction<CharSequence, Object, String> general = (cs, obj) -> cs + ":" + obj;
BinFunction<String, Integer, CharSequence> narrowed = BinFunction.narrow(general);
CharSequence out = narrowed.apply("id", 7); // "id:7"
```

- `narrow(...)` safely adapts contravariant input types and covariant output/exception types without allocating a
  wrapper lambda.

## Package Overview

| Package                                          | Highlights                                                                                                                                                                                            | Count     |
|--------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|-----------|
| `io.github.piscescup.pcommon.function`           | `UnaryOperator`, `Bin`/`Tri`/`Quad`/`Quin` (`Function`, `Consumer`, `Predicate`, `Operator`), `Obj<Primitive>*` (`Consumer`, `Predicate`, `To<P>Function`, `ToObjFunction`), `Memorized`              | 50 types  |
| `io.github.piscescup.pcommon.function.failable`  | `FailableRunnable`, `FailableSupplier`, `FailableCallable`, arity 1–5 `Failable*` (`Function`, `Consumer`, `Predicate`), `FailableFunctions`                                                          | 19 types  |
| `io.github.piscescup.pcommon.function.primitive` | `<Primitive>*` (`Supplier`, `Consumer`, `Predicate`, `Function`, `Operator`) and `To<Primitive>*Function` specializations across `boolean`, `byte`, `char`, `short`, `int`, `long`, `float`, `double` | 191 types |
