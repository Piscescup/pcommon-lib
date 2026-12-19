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
 * An optional prefix is stripped from mapped keys. Original keys always
 * retain the full property name.
 *
 * <pre>{@code
 * var jvm = new SystemPropertiesConfigSource(Set.of("server.port"));
 * var entries = jvm.load(); // includes server.port when set, e.g. with -Dserver.port=9090
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class SystemPropertiesConfigSource implements ConfigSource {
    private final Set<String> keys;
    private final String prefix;

    /**
     * Selects all string properties, including inherited property defaults.
     * Their iteration order is unspecified.
     */
    public SystemPropertiesConfigSource() {
        this("");
    }

    private SystemPropertiesConfigSource(String prefix) {
        keys = null;
        this.prefix = requireNonNull(prefix, "prefix");
    }

    /**
     * Selects properties by a case-sensitive prefix on each load.
     * Configuration keys omit that prefix, including in a later snapshot
     * containing newly added properties.
     *
     * @param prefix the literal prefix to remove
     * @return a source selecting matching string properties
     * @throws NullPointerException if the prefix is null
     * @since 1.0.0
     */
    public static SystemPropertiesConfigSource fromPrefix(String prefix) {
        return new SystemPropertiesConfigSource(prefix);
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
        prefix = "";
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
            if (!key.startsWith(prefix)) continue;
            String value = properties.getProperty(key);
            if (value != null) {
                entries.put(key.substring(prefix.length()), new ConfigEntry(value, ConfigOrigin.source(name(), key)));
            }
        }
        return Collections.unmodifiableMap(entries);
    }

    @Override
    public String toString() {
        return "SystemPropertiesConfigSource[keys=" + (keys == null ? "all" : keys.size()) + "]";
    }
}
