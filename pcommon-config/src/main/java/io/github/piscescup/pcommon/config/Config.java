package io.github.piscescup.pcommon.config;

import io.github.piscescup.pcommon.config.source.ConfigSource;
import io.github.piscescup.pcommon.config.source.EnvironmentConfigSource;
import io.github.piscescup.pcommon.config.source.MapConfigSource;
import io.github.piscescup.pcommon.config.source.PropertiesConfigSource;
import io.github.piscescup.pcommon.config.source.SystemPropertiesConfigSource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;

import static java.util.Objects.requireNonNull;

/**
 * An immutable snapshot of raw configuration histories. Sources are loaded
 * during {@link Builder#build()}. Typed reads apply the supplied definition
 * to the effective entry on each call, without performing further source I/O.
 *
 * <p>Optional interpolation applies only to winning assignments. The
 * {@link #trace(String)} method always retains the original values, while
 * {@link #effective(String)} exposes the text used for typed reads.
 *
 * <pre>{@code
 * var port = ConfigDefinition.integer("server.port")
 *     .withDefault(8080)
 *     .validate(p -> p >= 1 && p <= 65535, "port must be in range 1..65535");
 * var config = Config.builder()
 *     .defaults(Map.of("server.port", "8081"))
 *     .environment(Map.of("SERVER_PORT", "server.port"))
 *     .systemProperties(Set.of("server.port"))
 *     .build();
 * int value = config.get(port);
 * ConfigProperty history = config.trace(port.key());
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class Config {
    private final Map<String, ConfigProperty> properties;
    private final Map<String, ConfigEntry> effective;

    private Config(Map<String, ConfigProperty> properties, Map<String, ConfigEntry> effective) {
        this.properties = Collections.unmodifiableMap(properties);
        this.effective = Collections.unmodifiableMap(effective);
    }

    /**
     * {@return a new builder with no implicit sources}
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * {@return the read-only set of supplied keys in first encounter order}
     * Definition defaults do not add keys to a snapshot.
     */
    public Set<String> keys() {
        return properties.keySet();
    }

    /**
     * Looks up a raw assignment history without conversion or validation.
     *
     * @param key the configuration key after source mapping
     * @return the complete history, with the effective assignment last
     * @throws NoSuchElementException if no source supplied the key
     * @throws NullPointerException if the key is null
     */
    public ConfigProperty trace(String key) {
        var property = properties.get(requireNonNull(key, "key"));
        if (property == null) {
            throw missing(key);
        }
        return property;
    }

    /**
     * Finds the entry used for typed reads, including any enabled
     * interpolation. Definition defaults are excluded.
     *
     * @param key the key within this scope
     * @return the winning text and its source, including referenced origins
     * @throws NoSuchElementException if no source supplied this key
     * @since 1.0.0
     */
    public ConfigEntry effective(String key) {
        var entry = effective.get(requireNonNull(key, "key"));
        if (entry == null) throw missing(key);
        return entry;
    }

    /**
     * Selects keys beginning with a literal prefix and strips it from the
     * returned keys. Assignment order, original source names, original keys
     * and resolved references outside the scope are preserved.
     *
     * @param prefix the prefix, such as {@code "server."}
     * @return an immutable snapshot with relative keys
     * @throws NullPointerException if the prefix is null
     * @since 1.0.0
     */
    public Config scope(String prefix) {
        if (prefix.isEmpty()) return this;
        var selected = new LinkedHashMap<String, ConfigProperty>();
        var values = new LinkedHashMap<String, ConfigEntry>();
        properties.forEach((key, property) -> {
            if (key.startsWith(prefix)) {
                String local = key.substring(prefix.length());
                selected.put(local, new ConfigProperty(local, property.entries()));
                values.put(local, effective.get(key));
            }
        });
        return new Config(selected, values);
    }

    /**
     * Interprets the winning entry or, when absent, a definition default.
     * A conversion or validation failure retains the origin of the invalid
     * value. Earlier entries are never used to recover from a failure.
     * Runtime exceptions from user callbacks become failures. Errors propagate.
     *
     * @param definition the conversion, default and validation rules to apply
     * @param <T> the requested value type
     * @return a success, missing result or failure
     * @throws NullPointerException if the definition is null
     */
    public <T> ConfigResolution<T> resolve(ConfigDefinition<T> definition) {
        requireNonNull(definition, "definition");
        return definition.resolve(effective.get(definition.key()));
    }

    /**
     * Resolves each definition once in encounter order. Missing and failed
     * entries are collected alongside successes, even for repeated keys.
     *
     * @param definitions the definitions to evaluate
     * @return an unmodifiable list of all resolutions
     * @throws NullPointerException if the collection or a definition is null
     * @since 1.0.0
     */
    public List<ConfigResolution<?>> resolveAll(Collection<? extends ConfigDefinition<?>> definitions) {
        var results = new ArrayList<ConfigResolution<?>>(definitions.size());
        for (var definition : List.copyOf(definitions)) results.add(resolve(definition));
        return List.copyOf(results);
    }

    /**
     * Resolves the complete collection and rejects the batch if any
     * definition is missing or invalid. Each result retains its source.
     *
     * @param definitions the definitions to validate
     * @return all successes in encounter order
     * @throws ConfigValidationException if the batch has any problems
     * @throws NullPointerException if the collection or a definition is null
     * @since 1.0.0
     */
    public List<ConfigResolution.Success<?>> validateAll(Collection<? extends ConfigDefinition<?>> definitions) {
        var results = new ArrayList<ConfigResolution.Success<?>>();
        var problems = new ArrayList<ConfigResolution<?>>();
        for (var resolution : resolveAll(definitions)) {
            if (resolution instanceof ConfigResolution.Success<?> success) results.add(success);
            else problems.add(resolution);
        }
        if (!problems.isEmpty()) throw new ConfigValidationException(problems);
        return List.copyOf(results);
    }

    /**
     * Resolves the definition once and returns the value or throws.
     *
     * @param definition the rules for interpreting the entry
     * @param <T> the requested value type
     * @return the non-null typed value
     * @throws NullPointerException if the definition is null
     * @throws NoSuchElementException if no source or definition default supplies a value
     * @throws ConfigResolutionException if conversion or validation fails
     * @see #resolve(ConfigDefinition)
     */
    public <T> T get(ConfigDefinition<T> definition) {
        return resolve(definition).getOrThrow();
    }

    static NoSuchElementException missing(String key) {
        return new NoSuchElementException("Missing configuration key: " + key);
    }

    @Override
    public String toString() {
        return "Config[size=" + properties.size() + "]";
    }

    /**
     * A reusable, mutable list of sources in increasing precedence. Each build
     * starts with empty histories. Registering a source twice loads it twice.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public static final class Builder {
        private final List<ConfigSource> sources = new ArrayList<>();

        private int maxDepth;
        private int maxLength;

        private Builder() {}

        /**
         * Expands {@code ${key}} and {@code ${key:default}} across winning
         * entries at build time. The fallback is literal and applies only to
         * an absent key. Raw traces remain available. Expansion is disabled
         * by default and never evaluates expressions or consults other sources.
         *
         * @return this builder with a depth limit of 64 and an expanded
         *         length limit of 1,048,576 UTF-16 units per expanded value
         * @since 1.0.0
         */
        public Builder enableInterpolation() {
            return enableInterpolation(64, 1_048_576);
        }

        /**
         * Enables interpolation with explicit limits. The root and each
         * referenced key count as one level. Unchanged literal entries
         * are exempt from the expanded-length limit.
         *
         * @param maxDepth  maximum number of keys in a reference chain, from 1 to 256
         * @param maxLength maximum length of each expanded value in UTF-16 units
         * @return this builder
         * @throws IllegalArgumentException for invalid depth or negative length
         * @since 1.0.0
         */
        public Builder enableInterpolation(int maxDepth, int maxLength) {
            if (maxDepth < 1 || maxDepth > 256 || maxLength < 0) {
                throw new IllegalArgumentException("Invalid interpolation limits");
            }
            this.maxDepth = maxDepth;
            this.maxLength = maxLength;
            return this;
        }

        /**
         * Registers a source for loading at build time.
         *
         * @param source the source to append
         * @return this builder
         * @throws NullPointerException if the source is null
         */
        public Builder source(ConfigSource source) {
            sources.add(requireNonNull(source, "source"));
            return this;
        }

        /**
         * Captures a map named {@code Defaults} at this position in the list.
         * Register it first to give it the lowest precedence.
         *
         * @param values the raw defaults to capture now
         * @return this builder
         */
        public Builder defaults(Map<String, String> values) {
            return map("Defaults", values);
        }

        /**
         * Captures the supplied values immediately.
         *
         * @param name the display name recorded in each origin
         * @param values the raw map to capture
         * @return this builder
         * @see MapConfigSource
         */
        public Builder map(String name, Map<String, String> values) {
            return source(new MapConfigSource(name, values));
        }

        /**
         * Registers a UTF-8 properties file.
         *
         * @param path the file to open on each build
         * @return this builder
         */
        public Builder properties(Path path) {
            return source(PropertiesConfigSource.fromPath(path));
        }

        /**
         * Registers a UTF-8 properties resource using the current context loader.
         *
         * @param resource the class path resource name
         * @return this builder
         * @see PropertiesConfigSource#fromClasspath(String)
         */
        public Builder classpath(String resource) {
            return source(PropertiesConfigSource.fromClasspath(resource));
        }

        /**
         * Registers a UTF-8 properties resource using a specific class loader.
         *
         * @param loader the caller-owned class loader
         * @param resource the class path resource name
         * @return this builder
         */
        public Builder classpath(ClassLoader loader, String resource) {
            return source(PropertiesConfigSource.fromClasspath(loader, resource));
        }

        /**
         * Registers a file whose absence is allowed on any build.
         *
         * @param path the file to try
         * @return this builder
         * @see PropertiesConfigSource#fromOptionalPath(Path)
         * @since 1.0.0
         */
        public Builder optionalProperties(Path path) {
            return source(PropertiesConfigSource.fromOptionalPath(path));
        }

        /**
         * Registers an optional resource with the current context loader.
         *
         * @param resource the resource to try on each build
         * @return this builder
         * @since 1.0.0
         */
        public Builder optionalClasspath(String resource) {
            return source(PropertiesConfigSource.fromOptionalClasspath(resource));
        }

        /**
         * Registers an optional resource with an explicit class loader.
         *
         * @param loader   the caller-owned class loader
         * @param resource the resource to try on each build
         * @return this builder
         * @since 1.0.0
         */
        public Builder optionalClasspath(ClassLoader loader, String resource) {
            return source(PropertiesConfigSource.fromOptionalClasspath(loader, resource));
        }

        /**
         * Captures explicit environment variable mappings.
         *
         * @param mappings variable names mapped to configuration keys
         * @return this builder
         */
        public Builder environment(Map<String, String> mappings) {
            return source(new EnvironmentConfigSource(mappings));
        }

        /**
         * Registers all string-valued JVM system properties.
         *
         * @return this builder
         */
        public Builder systemProperties() {
            return source(new SystemPropertiesConfigSource());
        }

        /**
         * Captures a selection of JVM system property names.
         *
         * @param keys the keys to read on each build
         * @return this builder
         */
        public Builder systemProperties(Set<String> keys) {
            return source(new SystemPropertiesConfigSource(keys));
        }

        /**
         * Loads each registration once and appends entries in registration order.
         * A failed load leaves the builder reusable and previous snapshots intact.
         *
         * @return a new immutable snapshot, possibly empty
         * @throws IOException if a source cannot be loaded
         * @throws NullPointerException if a source returns a null map, key or entry
         * @throws IllegalArgumentException for duplicate source keys or invalid, cyclic,
         *                                  unresolved or oversized interpolation
         */
        public Config build() throws IOException {
            var histories = new LinkedHashMap<String, List<ConfigEntry>>();
            for (var source : sources) {
                var loaded = requireNonNull(source.load(), "source returned null");
                var seen = HashSet.<String>newHashSet(loaded.size());
                for (var mapping : loaded.entrySet()) {
                    String key = requireNonNull(mapping.getKey(), "key");
                    var entry = requireNonNull(mapping.getValue(), "entry");
                    if (!seen.add(key)) {
                        throw new IllegalArgumentException("Duplicate configuration key in " + source.name() + ": " + key);
                    }
                    histories.computeIfAbsent(key, k -> new ArrayList<>(1)).add(entry);
                }
            }
            var snapshot = LinkedHashMap.<String, ConfigProperty>newLinkedHashMap(histories.size());
            var winners = LinkedHashMap.<String, ConfigEntry>newLinkedHashMap(histories.size());
            histories.forEach((key, entries) -> {
                var property = new ConfigProperty(key, entries);
                snapshot.put(key, property);
                winners.put(key, property.effective());
            });
            return new Config(snapshot, maxDepth == 0 ? winners
                : new ConfigInterpolation(winners, maxDepth, maxLength).expand());
        }
    }
}
