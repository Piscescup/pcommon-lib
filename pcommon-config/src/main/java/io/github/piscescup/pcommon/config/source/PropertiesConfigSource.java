package io.github.piscescup.pcommon.config.source;

import io.github.piscescup.pcommon.config.ConfigEntry;
import io.github.piscescup.pcommon.config.ConfigOrigin;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Serial;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Properties;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.Objects.requireNonNull;

/**
 * Reads a UTF-8 {@code .properties} file or class path resource. Each load
 * opens a new stream, skips one optional leading byte order mark and uses
 * {@link Properties#load(java.io.Reader)} to interpret escapes and continuations.
 *
 * <pre>{@code
 * var bundled = PropertiesConfigSource.fromClasspath("application.properties");
 * var external = PropertiesConfigSource.fromPath(Path.of("config/application.properties"));
 * }</pre>
 *
 * @since 1.0.0
 */
public final class PropertiesConfigSource implements ConfigSource {
    @FunctionalInterface
    private interface Opener {
        InputStream open() throws IOException;
    }

    private final String name;
    private final Map<String, String> attributes;
    private final Opener opener;

    private PropertiesConfigSource(String name, Map<String, String> attributes, Opener opener) {
        this.name = name;
        this.attributes = attributes;
        this.opener = opener;
    }

    /**
     * Creates a source named {@code Properties}. Each origin records the
     * supplied path as its {@code path} attribute.
     *
     * @param path file to open on each load
     * @return a file source
     * @throws NullPointerException if the path is null
     */
    public static PropertiesConfigSource fromPath(Path path) {
        requireNonNull(path, "path");
        return new PropertiesConfigSource("Properties", Map.of("path", path.toString()),
            () -> Files.newInputStream(path));
    }

    /**
     * Captures the current thread's context class loader, falling back to the
     * system class loader if the context loader is null.
     *
     * @param resource class path resource name with an optional leading slash
     * @return a class path source
     * @throws NullPointerException if the resource is null
     * @throws IllegalArgumentException if the resource name is empty or just a slash
     * @see #fromClasspath(ClassLoader, String)
     */
    public static PropertiesConfigSource fromClasspath(String resource) {
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        return fromClasspath(loader == null ? ClassLoader.getSystemClassLoader() : loader, resource);
    }

    /**
     * Creates a source named {@code Classpath Properties}. Each origin records
     * the supplied name as its {@code resource} attribute. The caller retains
     * ownership of the class loader.
     *
     * @param loader class loader to search, including resources inside JARs
     * @param resource class path resource name with an optional leading slash
     * @return a class path source
     * @throws NullPointerException if either argument is null
     * @throws IllegalArgumentException if the resource name is empty or just a slash
     */
    public static PropertiesConfigSource fromClasspath(ClassLoader loader, String resource) {
        requireNonNull(loader, "loader");
        requireNonNull(resource, "resource");
        String path = resource.startsWith("/") ? resource.substring(1) : resource;
        if (path.isEmpty()) {
            throw new IllegalArgumentException("Missing class path resource name");
        }
        return new PropertiesConfigSource("Classpath Properties", Map.of("resource", resource), () -> {
            InputStream input = loader.getResourceAsStream(path);
            if (input == null) {
                throw new FileNotFoundException("Resource not found: " + resource);
            }
            return input;
        });
    }

    @Override
    public String name() {
        return name;
    }

    /**
     * Returns one entry per decoded key. A repeated key retains its first
     * position and takes its last value within this source.
     *
     * @return a fresh read-only snapshot in key encounter order
     * @throws IOException if the source cannot be opened, read or closed, or
     *         if it contains malformed UTF-8 or an invalid Unicode escape
     */
    @Override
    public Map<String, ConfigEntry> load() throws IOException {
        var properties = new OrderedProperties();
        try (var reader = new BufferedReader(new InputStreamReader(opener.open(), UTF_8.newDecoder()))) {
            reader.mark(1);
            if (reader.read() != '\uFEFF') {
                reader.reset();
            }
            properties.load(reader);
        } catch (CharacterCodingException | IllegalArgumentException failure) {
            throw new IOException("Invalid " + name + " content: " + attributes, failure);
        }

        var entries = LinkedHashMap.<String, ConfigEntry>newLinkedHashMap(properties.size());
        for (String key : properties.keyOrder) {
            var origin = ConfigOrigin.source(name, key, attributes);
            entries.put(key, new ConfigEntry(properties.getProperty(key), origin));
        }
        return Collections.unmodifiableMap(entries);
    }

    @Override
    public String toString() {
        return "PropertiesConfigSource[name=" + name + "]";
    }

    // Properties.load calls put for each decoded assignment. Its own key set
    // does not retain the order in which those assignments were read.
    private static final class OrderedProperties extends Properties {
        @Serial
        private static final long serialVersionUID = 1L;

        private final LinkedHashSet<String> keyOrder = new LinkedHashSet<>();

        @Override
        public synchronized Object put(Object key, Object value) {
            Object previous = super.put(key, value);
            keyOrder.add((String) key);
            return previous;
        }
    }
}
