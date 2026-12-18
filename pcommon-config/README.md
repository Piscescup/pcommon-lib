# pcommon-config

Build an immutable configuration snapshot, read typed values and trace which
source supplied each value. This standalone Java 25 module uses only `java.base`.

## Load a key from several sources

The example assumes a bundled `application.properties` and an external
`config/application.properties`. Omit either source if that file is not used.
Run the code in a method that handles or declares `IOException`.

```java
import io.github.piscescup.pcommon.config.Config;
import io.github.piscescup.pcommon.config.ConfigDefinition;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;

var port = ConfigDefinition.integer("server.port")
    .validate(p -> p >= 1 && p <= 65535, "expected a port in 1..65535");

var builder = Config.builder()
    .defaults(Map.of(port.key(), "8080"))
    .classpath("application.properties")
    .properties(Path.of("config/application.properties"))
    .environment(Map.of("SERVER_PORT", port.key()))
    .systemProperties(Set.of(port.key()));

Config config = builder.build();
int value = config.get(port);
var history = config.trace(port.key());
history.origin();      // The winning source, including the original key.
history.overridden();  // Earlier assignments in registration order.
```

The last registered source that supplies a key wins. A builder starts empty.
Each `build()` loads each registration once. Calling `builder.build()` again
reloads the sources, leaving existing snapshots unchanged even if the new
load fails. Reads on a snapshot never reopen a file or query the environment.

For example, with `server.port=8081` in the bundled file, `server.port=8082` in
the external file, `SERVER_PORT=9090` in the environment and `-Dserver.port=10000`
on the JVM, `value` is the integer `10000` and `history.entries()` contains
the following assignments.

| Source | Original key | Value |
| --- | --- | --- |
| Defaults | `server.port` | `8080` |
| Classpath Properties | `server.port` | `8081` |
| Properties | `server.port` | `8082` |
| Environment | `SERVER_PORT` | `9090` |
| System Properties | `server.port` | `10000` |

## Choose a read operation

| Call | Result | Missing key |
| --- | --- | --- |
| `config.trace("server.port")` | The raw `ConfigProperty`, including all overrides | Throws `NoSuchElementException` |
| `config.resolve(port)` | A typed `Success`, `Missing` or `Failure` | Validates the definition default if present, otherwise returns `Missing` |
| `config.get(port)` | The value of `config.resolve(port).getOrThrow()` | Uses the definition default if present, otherwise throws `NoSuchElementException` |

Use `config.keys()` to list supplied keys in first encounter order. A definition
can interpret a key even when the builder has never seen the definition.
Each typed read runs conversion and validation again. To inspect a result and
then use its value without repeating work, call `getOrThrow()` on that result.

### Two kinds of defaults

The builder's `defaults(map)` captures a source named `Defaults`. It participates
in assignment history at its registration position. Register it first for
lowest precedence. A definition's `withDefault(value)` applies only when **no**
source supplied the key. It skips conversion, runs validation and reports a
`ConfigOrigin.Definition`. It never adds an entry to `trace()` or `keys()`.

```java
import io.github.piscescup.pcommon.config.Config;
import io.github.piscescup.pcommon.config.ConfigDefinition;
import io.github.piscescup.pcommon.config.ConfigResolution;
import java.time.Duration;

var timeout = ConfigDefinition.of("server.timeout", Duration::parse)
    .withDefault(Duration.ofSeconds(5))
    .validate(d -> d.isPositive(), "timeout must be positive");
var empty = Config.builder().build();
var result = empty.resolve(timeout);
if (result instanceof ConfigResolution.Success<Duration> success) {
    success.value();   // PT5S
    success.origin();  // ConfigOrigin.Definition("server.timeout")
}
```

### Diagnose invalid values

A supplied value takes precedence even when it is empty, malformed or out of
range. A failed conversion or validation never falls back to an earlier entry
or a definition default.

```java
import io.github.piscescup.pcommon.config.Config;
import io.github.piscescup.pcommon.config.ConfigDefinition;
import io.github.piscescup.pcommon.config.ConfigResolution;
import java.util.Map;

var port = ConfigDefinition.integer("server.port")
    .withDefault(8080)
    .validate(p -> p >= 1 && p <= 65535, "expected a port in 1..65535");
var config = Config.builder()
    .map("local", Map.of(port.key(), "9090"))
    .map("deployment", Map.of(port.key(), "70000"))
    .build();

var result = config.resolve(port);
String summary = switch (result) {
    case ConfigResolution.Success<Integer> success -> success.origin().sourceName();
    case ConfigResolution.Missing<Integer> missing -> missing.key();
    case ConfigResolution.Failure<Integer> failure -> failure.stage() + " in " + failure.origin().sourceName();
};
// summary is "VALIDATION in deployment"
config.trace(port.key()).overridden().getFirst().value(); // "9090"
```

When two files have the same source name, inspect the location recorded in the
origin. For example, if `failure.origin()` is a `ConfigOrigin.Source source`,
`source.attributes().get("path")` identifies the file that supplied the invalid
value. For a classpath source use `"resource"`. For an environment mapping use
`source.originalKey()` to identify the variable to fix.

- `string(key)` preserves whitespace and empty strings. `integer(key)` uses
  `Integer.valueOf`. `bool(key)` accepts only `true` and `false` in any mix of
  ASCII uppercase and lowercase letters. Surrounding whitespace and lookalikes
  such as the long s in `falſe` cause a conversion failure.
  Use `of(key, converter)` for other types or explicit text normalization.
- A converter returning null or throwing a runtime exception produces a
  `CONVERSION` failure. Rules added with `validate(predicate, message)` run in
  order. The first false result or runtime exception produces a `VALIDATION`
  failure. Errors propagate. A thrown exception is available via `failure.cause()`.
- `get()` and `getOrThrow()` throw `ConfigResolutionException` on failure.
  Its `failure()` exposes the structured failure before Java serialization.
  Keep rule descriptions free of secrets. The original cause may contain raw
  input, so review it before logging a stack trace.
- Definition modifiers return new definitions. Callbacks and typed defaults
  are retained by reference. Use immutable defaults and stateless callbacks
  when sharing a definition.

## Read environment variables and JVM properties

- `EnvironmentConfigSource` captures the mapping from variable name to
  configuration key. On each load it calls `System.getenv(name)` for each
  requested variable in mapping order. For `SERVER_PORT` above, the map key is
  `server.port` and `origin().originalKey()` is `SERVER_PORT`. Duplicate target
  keys are rejected during construction, even if a variable is absent.
- `new SystemPropertiesConfigSource(Set.of("server.port"))` captures the selection
  and reads current JVM properties in selection order. An empty set selects
  nothing. `new SystemPropertiesConfigSource()` reads all string properties,
  including inherited defaults, in unspecified order.
- Both return fresh read-only snapshots. Missing names are omitted. Empty
  strings and whitespace are preserved. Prefer explicit selections when the
  process may hold unrelated sensitive configuration.

## Read UTF-8 properties

`PropertiesConfigSource.fromPath(path)` records `path.toString()` under the
`path` origin attribute. `fromClasspath(resource)` captures the current thread's
context class loader, falling back to the system loader. Use
`fromClasspath(loader, resource)` to choose a loader explicitly. The supplied
resource name is retained under `resource` and may start with one slash.
An empty name, a trailing slash or consecutive slashes cause an
`IllegalArgumentException` when the source is created.

Each load resolves the resource again. A file system directory or a JAR
directory entry such as `conf` causes an `IOException`. An empty file is valid
and returns an empty snapshot. If the loader supplies no resource URL, the
source uses `getResourceAsStream` to support stream-only class loaders.

Each load opens and closes its own stream, strips one optional leading UTF-8
BOM and decodes Java properties syntax with `Properties.load(Reader)`. Keys and
values reflect the decoded text, including escape sequences and continuations.
A repeated key stays at its first position and takes its last value. Origins
record the decoded key and location without line numbers.

Missing files and resources, malformed UTF-8 and invalid Unicode escapes fail
the load with `IOException`.

## Capture a map

```java
import io.github.piscescup.pcommon.config.source.MapConfigSource;
import java.util.LinkedHashMap;

var values = new LinkedHashMap<String, String>();
values.put("server.port", "8080");
var defaults = new MapConfigSource("Defaults", values);
values.put("server.port", "9090");

var entries = defaults.load();
entries.get("server.port").value();               // "8080"
entries.get("server.port").origin().sourceName(); // "Defaults"
boolean sameSnapshot = entries == defaults.load(); // true
```

`MapConfigSource` converts the input once during construction and preserves its
iteration order, keys and raw string values. Each `load()` returns the same
read-only map. The single-argument constructor uses the source name `Map`.
Empty maps are allowed. Null names, maps, keys or values are rejected, as are
distinct keys that compare equal under `String.equals`. Printing the source
shows only its name and entry count.

## Implement a source

`ConfigSource` exposes a display name and a repeatable `load()` operation.
The map key is the configuration key after mapping. The origin preserves the
original key. This example reads a file as a single raw string.

```java
import io.github.piscescup.pcommon.config.ConfigEntry;
import io.github.piscescup.pcommon.config.ConfigOrigin;
import io.github.piscescup.pcommon.config.source.ConfigSource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

record PortFile(Path path) implements ConfigSource {
    @Override
    public String name() {
        return path.getFileName().toString();
    }

    @Override
    public Map<String, ConfigEntry> load() throws IOException {
        var origin = ConfigOrigin.source(name(), "port", Map.of("path", path.toString()));
        return Map.of("server.port", new ConfigEntry(Files.readString(path), origin));
    }
}
```

Register a custom source with `Config.builder().source(new PortFile(path)).build()`.
Each source returns a read-only snapshot, possibly empty, with no null keys or
entries. If multiple original keys map to the same configuration key, the source
must handle the collision before returning. Each map holds one entry per key.

## Trace a property

```java
import io.github.piscescup.pcommon.config.ConfigEntry;
import io.github.piscescup.pcommon.config.ConfigOrigin;
import io.github.piscescup.pcommon.config.ConfigProperty;
import java.util.List;

var port = new ConfigProperty("server.port", List.of(
        new ConfigEntry("8080", ConfigOrigin.source("Defaults", "server.port")),
        new ConfigEntry("9090", ConfigOrigin.source("Environment", "SERVER_PORT"))
));
port.value();                         // "9090"
port.origin().originalKey();          // "SERVER_PORT"
port.overridden().getFirst().value(); // "8080"
port.overrideCount();                 // 1
```

The constructor snapshots the list exactly as supplied. The last entry wins.
Reversing the list above makes `8080` effective. Repeated sources and identical
entries remain in the history and count toward `overrideCount()`.
`entries()` and `overridden()` are read-only. Equality includes the mapped key
and the entire history. An empty list throws `IllegalArgumentException`.
A null key, list or entry throws `NullPointerException`.

## Source entries and definition defaults

```java
import io.github.piscescup.pcommon.config.ConfigEntry;
import io.github.piscescup.pcommon.config.ConfigOrigin;
import java.util.Map;

var file = ConfigOrigin.source("Properties", "server.port",
        Map.of("path", "config/app.properties", "line", "15"));
var port = new ConfigEntry("9090", file);
port.origin().attributes().get("line"); // "15"
var fallback = new ConfigOrigin.Definition("server.port");
```

- `ConfigEntry` holds a non-null raw string and its `ConfigOrigin.Source`. Empty
  strings and whitespace are preserved. Its `toString()` hides the raw value and
  source metadata. The accessors still expose the original data.
- `ConfigOrigin.Source` retains its name, original key before mapping and a read-only
  snapshot of string attributes in encounter order. `ConfigOrigin.source(...)` rejects
  duplicate attribute keys under `String.equals` with `IllegalArgumentException`.
  The origin's `toString()` shows only the attribute count alongside the source name
  and original key. A defaults map counts as a source.
- `ConfigOrigin.Definition` identifies a fallback supplied by a configuration
  definition. Its `definitionName()` identifies the key that owns the default.

`ConfigOrigin` and `ConfigOrigin.Source` are sealed. Custom loaders implement
`ConfigSource` and can supply metadata through `ConfigOrigin.source(...)`.
Keep values and credentials out of attributes, which may appear in diagnostic output.
