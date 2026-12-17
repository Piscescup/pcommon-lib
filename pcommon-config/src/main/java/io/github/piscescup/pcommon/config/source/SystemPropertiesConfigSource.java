package io.github.piscescup.pcommon.config.source;

import io.github.piscescup.pcommon.config.ConfigEntry;
import io.github.piscescup.pcommon.config.ConfigOrigin;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import static java.util.Objects.requireNonNull;

/**
 * Reads the current JVM system properties on each call to {@link #load()}.
 * Property names are used unchanged as both configuration and original keys.
 *
 * <pre>{@code
 * var jvm = new SystemPropertiesConfigSource(Set.of("server.port"));
 * var entries = jvm.load(); // includes server.port when set, e.g. with -Dserver.port=9090
 * }</pre>
 *
 * @since 1.0.0
 */
public final class SystemPropertiesConfigSource implements ConfigSource {
    private final Set<String> keys;

    /**
     * Selects all string properties, including inherited property defaults.
     * Their iteration order is unspecified.
     */
    public SystemPropertiesConfigSource() {
        keys = null;
    }

    /**
     * Captures the selected keys in encounter order. An empty set selects none.
     *
     * @param keys property names to read on each load
     * @throws NullPointerException if the set or a key is null
     * @throws IllegalArgumentException if distinct input keys are equal strings
     */
    public SystemPropertiesConfigSource(Set<String> keys) {
        requireNonNull(keys, "keys");
        var copy = LinkedHashSet.<String>newLinkedHashSet(keys.size());
        for (String key : keys) {
            if (!copy.add(requireNonNull(key, "key"))) {
                throw new IllegalArgumentException("Duplicate system property: " + key);
            }
        }
        this.keys = Collections.unmodifiableSet(copy);
    }

    @Override
    public String name() {
        return "System Properties";
    }

    /**
     * Skips missing properties and those without a string value.
     *
     * @return a fresh read-only snapshot, preserving empty strings and whitespace
     */
    @Override
    public Map<String, ConfigEntry> load() {
        var properties = System.getProperties();
        var selected = keys == null ? properties.stringPropertyNames() : keys;
        var entries = LinkedHashMap.<String, ConfigEntry>newLinkedHashMap(selected.size());
        for (String key : selected) {
            String value = properties.getProperty(key);
            if (value != null) {
                entries.put(key, new ConfigEntry(value, ConfigOrigin.source(name(), key)));
            }
        }
        return Collections.unmodifiableMap(entries);
    }

    @Override
    public String toString() {
        return "SystemPropertiesConfigSource[keys=" + (keys == null ? "all" : keys.size()) + "]";
    }
}
