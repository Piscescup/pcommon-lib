package io.github.piscescup.pcommon.config;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import static java.util.Objects.requireNonNull;

/**
 * Identifies where a configuration value came from. An explicit entry,
 * including one from a defaults map, has a {@link Source} origin. A fallback
 * supplied by a configuration definition has a {@link Definition} origin.
 *
 * <pre>{@code
 * ConfigOrigin.Source env = ConfigOrigin.source("Environment", "SERVER_PORT");
 * ConfigOrigin.Definition fallback = new ConfigOrigin.Definition("server.port");
 * }</pre>
 *
 * @since 1.0.0
 */
public sealed interface ConfigOrigin permits ConfigOrigin.Source, ConfigOrigin.Definition {
    /**
     * {@return the display name of the source or fallback}
     */
    String sourceName();

    /**
     * The origin of a supplied entry, before any key mapping. Its string
     * representation includes the attribute count without the attribute contents.
     */
    sealed interface Source extends ConfigOrigin permits SourceSnapshot {
        /**
         * {@return the key as supplied by the source, such as {@code SERVER_PORT}}
         */
        String originalKey();

        /**
         * {@return an unmodifiable snapshot of source metadata in encounter order}
         */
        Map<String, String> attributes();
    }

    /**
     * A default value supplied by a configuration definition.
     *
     * @param definitionName the name of the definition that supplied the default
     */
    record Definition(String definitionName) implements ConfigOrigin {
        /**
         * Captures the name of the definition that supplied the fallback.
         *
         * @param definitionName the configuration definition's name
         * @throws NullPointerException if the name is null
         */
        public Definition {
            requireNonNull(definitionName, "definitionName");
        }

        @Override
        public String sourceName() {
            return "ConfigDefinition Default";
        }
    }

    /**
     * Creates a source origin with no additional metadata.
     *
     * @param sourceName  the display name of the source
     * @param originalKey the key before mapping
     * @return the captured source origin
     * @throws NullPointerException if either argument is null
     */
    static Source source(String sourceName, String originalKey) {
        return source(sourceName, originalKey, Map.of());
    }

    /**
     * Captures a source origin. Subsequent changes to the supplied map
     * leave the captured attributes unchanged.
     *
     * @param sourceName  the display name of the source
     * @param originalKey the key before mapping
     * @param attributes  diagnostic metadata such as a file path or line number
     * @return the captured source origin
     * @throws NullPointerException if any argument, attribute key or attribute value is null
     * @throws IllegalArgumentException if distinct attribute keys are equal strings
     */
    static Source source(String sourceName, String originalKey, Map<String, String> attributes) {
        return new SourceSnapshot(sourceName, originalKey, attributes);
    }
}

record SourceSnapshot(String sourceName, String originalKey, Map<String, String> attributes)
    implements ConfigOrigin.Source {

    SourceSnapshot {
        requireNonNull(sourceName, "sourceName");
        requireNonNull(originalKey, "originalKey");
        requireNonNull(attributes, "attributes");
        if (attributes.isEmpty()) {
            attributes = Map.of();
        } else {
            var copy = LinkedHashMap.<String, String>newLinkedHashMap(attributes.size());
            for (var entry : attributes.entrySet()) {
                String key = requireNonNull(entry.getKey(), "attribute key");
                String value = requireNonNull(entry.getValue(), "attribute value");
                if (copy.putIfAbsent(key, value) != null) {
                    throw new IllegalArgumentException("Duplicate attribute key: " + key);
                }
            }
            attributes = Collections.unmodifiableMap(copy);
        }
    }

    @Override
    public String toString() {
        return "Source[sourceName=" + sourceName + ", originalKey=" + originalKey
            + ", attributes=" + attributes.size() + "]";
    }
}
