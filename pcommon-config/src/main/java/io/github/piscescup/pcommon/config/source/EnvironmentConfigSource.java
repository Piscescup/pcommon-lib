package io.github.piscescup.pcommon.config.source;

import io.github.piscescup.pcommon.config.ConfigEntry;
import io.github.piscescup.pcommon.config.ConfigOrigin;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;

import static java.util.Objects.requireNonNull;

/**
 * Reads explicitly mapped environment variables with {@link System#getenv(String)}.
 * Each entry retains the requested variable name as its original key.
 *
 * <pre>{@code
 * var environment = new EnvironmentConfigSource(Map.of("SERVER_PORT", "server.port"));
 * var entry = environment.load().get("server.port");
 * if (entry != null) {
 *     entry.origin().originalKey(); // "SERVER_PORT"
 * }
 * }</pre>
 *
 * @since 1.0.0
 */
public final class EnvironmentConfigSource implements ConfigSource {
    private final Map<String, String> mappings;

    /**
     * Captures mappings in encounter order without reading the environment.
     * Two variables cannot target the same key, even if one is absent.
     *
     * @param mappings environment variable names mapped to configuration keys
     * @throws NullPointerException if the map, a variable name or a key is null
     * @throws IllegalArgumentException if a variable name or target key occurs twice
     */
    public EnvironmentConfigSource(Map<String, String> mappings) {
        requireNonNull(mappings, "mappings");
        var copy = LinkedHashMap.<String, String>newLinkedHashMap(mappings.size());
        var targets = HashSet.<String>newHashSet(mappings.size());
        for (var mapping : mappings.entrySet()) {
            String variable = requireNonNull(mapping.getKey(), "variable");
            String key = requireNonNull(mapping.getValue(), "key");
            if (copy.putIfAbsent(variable, key) != null) {
                throw new IllegalArgumentException("Duplicate environment variable: " + variable);
            }
            if (!targets.add(key)) {
                throw new IllegalArgumentException("Duplicate configuration key: " + key);
            }
        }
        this.mappings = Collections.unmodifiableMap(copy);
    }

    @Override
    public String name() {
        return "Environment";
    }

    /**
     * Looks up only the selected variables, using the platform's name matching rules.
     * Missing variables are omitted. Empty strings and whitespace are preserved.
     *
     * @return a fresh read-only snapshot in mapping order
     */
    @Override
    public Map<String, ConfigEntry> load() {
        var entries = LinkedHashMap.<String, ConfigEntry>newLinkedHashMap(mappings.size());
        for (var mapping : mappings.entrySet()) {
            String variable = mapping.getKey();
            String value = System.getenv(variable);
            if (value != null) {
                entries.put(mapping.getValue(), new ConfigEntry(value, ConfigOrigin.source(name(), variable)));
            }
        }
        return Collections.unmodifiableMap(entries);
    }

    @Override
    public String toString() {
        return "EnvironmentConfigSource[mappings=" + mappings.size() + "]";
    }
}
