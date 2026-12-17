package io.github.piscescup.pcommon.config;

import static java.util.Objects.requireNonNull;

/**
 * One raw assignment from a configuration source. The source records the
 * original key and any source metadata. Definition defaults are excluded
 * from the history of supplied entries.
 *
 * <pre>{@code
 * var port = new ConfigEntry("9090", ConfigOrigin.source("Environment", "SERVER_PORT"));
 * port.value();                // "9090"
 * port.origin().originalKey(); // "SERVER_PORT"
 * }</pre>
 *
 * @param value  the exact text supplied, including empty strings and whitespace
 * @param origin the source of this assignment
 * @since 1.0.0
 */
public record ConfigEntry(String value, ConfigOrigin.Source origin) {
    /**
     * Captures an assignment without trimming or converting its value.
     *
     * @param value  the raw text
     * @param origin the source of this assignment
     * @throws NullPointerException if either argument is null
     */
    public ConfigEntry {
        requireNonNull(value, "value");
        requireNonNull(origin, "origin");
    }

    /**
     * {@return a redacted summary that omits the value and origin metadata}
     */
    @Override
    public String toString() {
        return "ConfigEntry[value=<redacted>]";
    }
}
