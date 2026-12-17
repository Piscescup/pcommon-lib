package io.github.piscescup.pcommon.config.source;

import io.github.piscescup.pcommon.config.ConfigEntry;
import io.github.piscescup.pcommon.config.ConfigOrigin;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import static java.util.Objects.requireNonNull;

/**
 * A configuration source that captures a map once, during construction.
 * Keys and values retain their original text and the map's encounter order.
 * Each entry records this source's name and its original key.
 *
 * <pre>{@code
 * var defaults = new MapConfigSource("Defaults", Map.of("server.port", "8080"));
 * var port = defaults.load().get("server.port");
 * port.value();               // "8080"
 * port.origin().sourceName(); // "Defaults"
 * }</pre>
 *
 * @since 1.0.0
 */
public final class MapConfigSource implements ConfigSource {
    private final String name;
    private final Map<String, ConfigEntry> entries;

    /**
     * Captures a source named {@code Map}.
     *
     * @param values the raw configuration, possibly empty
     * @throws NullPointerException if the map, a key or a value is null
     * @throws IllegalArgumentException if distinct input keys are equal strings
     */
    public MapConfigSource(Map<String, String> values) {
        this("Map", values);
    }

    /**
     * Captures a named source. Changes to the input map after construction
     * leave the snapshot unchanged.
     *
     * @param name   the source name used in each entry's origin
     * @param values the raw configuration, possibly empty
     * @throws NullPointerException if the name, map, a key or a value is null
     * @throws IllegalArgumentException if distinct input keys are equal strings
     */
    public MapConfigSource(String name, Map<String, String> values) {
        this.name = requireNonNull(name, "name");
        requireNonNull(values, "values");
        var snapshot = LinkedHashMap.<String, ConfigEntry>newLinkedHashMap(values.size());
        for (var entry : values.entrySet()) {
            String key = requireNonNull(entry.getKey(), "key");
            var origin = ConfigOrigin.source(name, key);
            var assignment = new ConfigEntry(entry.getValue(), origin);
            if (snapshot.putIfAbsent(key, assignment) != null) {
                throw new IllegalArgumentException("Duplicate configuration key: " + key);
            }
        }
        this.entries = Collections.unmodifiableMap(snapshot);
    }

    @Override
    public String name() {
        return name;
    }

    /**
     * {@return the same immutable snapshot on every call}
     */
    @Override
    public Map<String, ConfigEntry> load() {
        return entries;
    }

    /**
     * {@return a summary containing only the source name and entry count}
     */
    @Override
    public String toString() {
        return "MapConfigSource[name=" + name + ", size=" + entries.size() + "]";
    }
}
