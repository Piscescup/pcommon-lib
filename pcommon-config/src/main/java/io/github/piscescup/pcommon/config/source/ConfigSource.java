package io.github.piscescup.pcommon.config.source;

import io.github.piscescup.pcommon.config.ConfigEntry;
import io.github.piscescup.pcommon.config.ConfigOrigin;
import io.github.piscescup.pcommon.config.ConfigProperty;

import java.io.IOException;
import java.util.Map;

/**
 * Loads raw configuration entries from a single source.
 *
 * <p>Each entry key in the map returned by {@link #load()} is the normalized
 * configuration key after any source-specific mapping. Each entry's
 * {@link ConfigOrigin.Source} preserves the original key before mapping (for example,
 * {@code SERVER_PORT} mapped to {@code server.port}).
 *
 * <p>Callers combine entries for the same mapped key across sources in a
 * {@link ConfigProperty}, where list position determines precedence (the last entry
 * wins).
 *
 * <pre>{@code
 * ConfigSource source = new ConfigSource() {
 *     @Override
 *     public String name() {
 *         return "Custom";
 *     }
 *
 *     @Override
 *     public Map<String, ConfigEntry> load() {
 *         var origin = ConfigOrigin.source(name(), "SERVER_PORT");
 *         return Map.of("server.port", new ConfigEntry("8080", origin));
 *     }
 * };
 * Map<String, ConfigEntry> entries = source.load();
 * }</pre>
 *
 * @apiNote {@link io.github.piscescup.pcommon.config.Config.Builder#build()} loads
 * each registered source once per build and rejects a {@code null} map, {@code null}
 * keys or entries, or duplicate keys from the same source. Thread safety of concurrent
 * {@link #load()} calls depends on the implementation.
 * @implSpec Implementations must return a non-null display name from {@link #name()}
 * and a non-null, read-only snapshot map in encounter order from {@link #load()},
 * containing no {@code null} keys or entries. Implementations must resolve collisions
 * between keys mapped to the same name before returning, close any resources opened
 * during loading, and leave previously returned snapshots unchanged.
 * @since 1.0.0
 */
public interface ConfigSource {
    /**
     * {@return the non-null display name of this source}
     */
    String name();

    /**
     * Reads this source without converting values or applying definition defaults.
     * Implementations handle collisions between keys mapped to the same name
     * before returning the map. Each call must close any resources it opens
     * and leave previously returned snapshots unchanged.
     *
     * @return a non-null, read-only snapshot in encounter order, possibly empty,
     *         with no null keys or entries
     * @throws IOException if reading the source fails
     */
    Map<String, ConfigEntry> load() throws IOException;
}
