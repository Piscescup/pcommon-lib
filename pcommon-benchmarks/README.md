# pcommon-benchmarks

JMH microbenchmark suite comparing `pcommon-collection` and `pcommon-stream` operations against standard JDK baselines on Java 25.

> This module is enabled only via the Maven `benchmarks` profile and is **excluded from publication** (`maven.deploy.skip=true`). Application projects should not depend on it.

## Features

- **JDK baseline comparisons**: Measures `pcommon` implementations directly against idiomatic JDK counterparts on identical deterministically seeded inputs.
- **Built-in result verification**: Before each benchmark trial, `@Setup` generates the batch using a fixed random seed and asserts element-by-element equality between the `pcommon` outputs and the JDK baseline (excluded from timed measurement).
- **Executable shaded JAR**: Produces a self-contained `pcommon-benchmarks/target/benchmarks.jar` runnable with standard JMH CLI flags and profilers (such as `-prof gc`).

## Build & Quick Start

Run from the repository root with **JDK 25** and **Maven 3.9+** (verify both `java -version` and `mvn -version` point to JDK 25):

```shell
mvn -Pbenchmarks -pl pcommon-benchmarks -am clean package
java -jar pcommon-benchmarks/target/benchmarks.jar -l
```

Run a fast smoke test (in-process, 1 short iteration, no warmup — verifies discovery and correctness only; **do not** use its timings for performance conclusions):

```shell
java -jar pcommon-benchmarks/target/benchmarks.jar \
  -p size=1000 -p distinctPercent=10 -p k=10 \
  -wi 0 -i 1 -r 100ms -f 0 -foe true
```

## Dependencies

- **Project modules**: `pcommon-collection`, `pcommon-stream` (plus their transitive `pcommon-*` modules).
- **Benchmark harness**: `org.openjdk.jmh:jmh-core:1.37` and `jmh-generator-annprocess:1.37`.

## Benchmark Scenarios

Every benchmark processes an entire input batch sequentially and returns an unmodifiable list in the same canonical order. The suite exposes **5 benchmark methods** across 2 classes:

| Scenario | JDK Baseline | `pcommon` Implementation | Default `@Param` Values |
| --- | --- | --- | --- |
| Keep the first event per user ID in encounter order (`DistinctByBenchmark`) | `LinkedHashMap.putIfAbsent` copied to a list | `ListUtils.distinctBy`, `MoreGatherers.distinctBy` | `size`: `1000`, `100000`; `distinctPercent`: `10`, `100` |
| Select the top `K` highest-scoring players, keeping earlier players on ties (`TopKBenchmark`) | `Stream.sorted(...).limit(k)` | `MoreCollectors.topK` | `size`: `1000`, `100000`; `k`: `10`, `1000` |

## Running Full Measurements

By default, each parameter combination runs with **2 forks**, **3 warmup iterations** (1s each), and **5 measurement iterations** (1s each), reporting average time per batch (`us/op`).

```shell
# Run the full suite and export JSON results
java -jar pcommon-benchmarks/target/benchmarks.jar \
  -foe true -rf json -rff pcommon-benchmarks/target/results.json

# Profile deduplication throughput and allocation rate
java -jar pcommon-benchmarks/target/benchmarks.jar DistinctByBenchmark \
  -p size=100000 -p distinctPercent=10,100 -prof gc

# Observe Top-K scaling across small, medium, and large K values
java -jar pcommon-benchmarks/target/benchmarks.jar TopKBenchmark \
  -p size=100000 -p k=10,1000,50000 -prof gc
```

Compare results only on the same machine, JDK, JVM flags, and input size. Check both `us/op` (average microseconds per batch), error margins, and `gc.alloc.rate.norm` (bytes allocated per batch); increase measurement iterations when results are close.
