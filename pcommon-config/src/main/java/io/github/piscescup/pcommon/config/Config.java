package io.github.piscescup.pcommon.config;

import io.github.piscescup.pcommon.config.source.ConfigSource;
import io.github.piscescup.pcommon.config.source.EnvironmentConfigSource;
import io.github.piscescup.pcommon.config.source.MapConfigSource;
import io.github.piscescup.pcommon.config.source.PropertiesConfigSource;
import io.github.piscescup.pcommon.config.source.SystemPropertiesConfigSource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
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
 * @since 1.0.0
 */
public final class Config {
    private final Map<String, ConfigProperty> properties;

    private Config(Map<String, List<ConfigEntry>> histories) {
        var snapshot = LinkedHashMap.<String, ConfigProperty>newLinkedHashMap(histories.size());
        histories.forEach((key, entries) -> snapshot.put(key, new ConfigProperty(key, entries)));
        properties = Collections.unmodifiableMap(snapshot);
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
        return definition.resolve(properties.get(definition.key()));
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
     * @since 1.0.0
     */
    public static final class Builder {
        private final List<ConfigSource> sources = new ArrayList<>();

        private Builder() {}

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
         * @throws IllegalArgumentException if one source returns equal string keys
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
            return new Config(histories);
        }
    }
}
