package io.github.piscescup.pcommon.config.source;

import io.github.piscescup.pcommon.config.ConfigEntry;
import io.github.piscescup.pcommon.config.ConfigOrigin;
import io.github.piscescup.pcommon.config.ConfigProperty;

import java.io.IOException;
import java.util.Map;

/**
 * Loads raw configuration entries from one source. Each map key is the
 * configuration key after mapping. The entry's {@link ConfigOrigin.Source}
 * preserves the original key, for example {@code SERVER_PORT} for
 * {@code server.port}.
 *
 * <p>Callers combine entries for the same key in a {@link ConfigProperty}.
 * Their position in that list determines precedence.</p>
 *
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
