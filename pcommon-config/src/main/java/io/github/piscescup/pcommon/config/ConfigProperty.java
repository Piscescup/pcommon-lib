package io.github.piscescup.pcommon.config;

import java.util.List;

import static java.util.Objects.requireNonNull;

/**
 * An immutable history of assignments to one configuration key. The last
 * entry is effective. Earlier assignments remain in the history even when
 * their values match the effective value.
 *
 * <pre>{@code
 * var port = new ConfigProperty("server.port", List.of(
 *     new ConfigEntry("8080", ConfigOrigin.source("Defaults", "server.port")),
 *     new ConfigEntry("9090", ConfigOrigin.source("Environment", "SERVER_PORT"))
 * ));
 * port.value();                // "9090"
 * port.origin().originalKey(); // "SERVER_PORT"
 * port.overrideCount();        // 1
 * }</pre>
 *
 * @param key     the configuration key after any source-specific mapping
 * @param entries assignments from lowest to highest precedence
 * @since 1.0.0
 */
public record ConfigProperty(String key, List<ConfigEntry> entries) {
    /**
     * Copies the entries in the supplied list order, preserving duplicates.
     *
     * @param key     the mapped configuration key
     * @param entries the nonempty assignment history
     * @throws NullPointerException if the key, list or any entry is null
     * @throws IllegalArgumentException if the list is empty
     */
    public ConfigProperty {
        requireNonNull(key, "key");
        entries = List.copyOf(entries);
        if (entries.isEmpty()) {
            throw new IllegalArgumentException("A configuration property requires at least one entry");
        }
    }

    /**
     * {@return the last entry in the supplied list}
     */
    public ConfigEntry effective() {
        return entries.getLast();
    }

    /**
     * {@return the raw value of the effective entry}
     */
    public String value() {
        return effective().value();
    }

    /**
     * {@return the source of the effective entry}
     */
    public ConfigOrigin.Source origin() {
        return effective().origin();
    }

    /**
     * {@return an unmodifiable list of all earlier assignments in their original list order}
     */
    public List<ConfigEntry> overridden() {
        return entries.subList(0, overrideCount());
    }

    /**
     * {@return whether an earlier assignment was overridden}
     */
    public boolean hasOverrides() {
        return entries.size() > 1;
    }

    /**
     * {@return the number of assignments preceding the effective entry}
     */
    public int overrideCount() {
        return entries.size() - 1;
    }
}
