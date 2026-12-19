package io.github.piscescup.pcommon.config.source;

import io.github.piscescup.pcommon.config.ConfigEntry;
import io.github.piscescup.pcommon.config.ConfigOrigin;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Serial;
import java.net.JarURLConnection;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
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
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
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
     * Reads a file if present. Only an absent file at open time supplies
     * an empty snapshot. Access, decoding and read failures still propagate.
     *
     * @param path the path to try on each load
     * @return an optional file source
     * @throws NullPointerException if the path is null
     * @since 1.0.0
     */
    public static PropertiesConfigSource fromOptionalPath(Path path) {
        requireNonNull(path, "path");
        return new PropertiesConfigSource("Properties", Map.of("path", path.toString()), () -> {
            try {
                return Files.newInputStream(path);
            } catch (NoSuchFileException missing) {
                return InputStream.nullInputStream();
            }
        });
    }

    /**
     * Captures the current thread's context class loader, falling back to the
     * system class loader if the context loader is null.
     *
     * @param resource class path resource name with an optional leading slash
     * @return a class path source
     * @throws NullPointerException if the resource is null
     * @throws IllegalArgumentException if the name is empty, ends with a slash or contains consecutive slashes
     * @see #fromClasspath(ClassLoader, String)
     */
    public static PropertiesConfigSource fromClasspath(String resource) {
        return fromClasspath(contextLoader(), resource);
    }

    private static ClassLoader contextLoader() {
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        return loader == null ? ClassLoader.getSystemClassLoader() : loader;
    }

    /**
     * Looks for a resource using the current context loader. Missing resources
     * supply an empty snapshot on that load.
     *
     * @param resource the class path resource name
     * @return an optional resource source
     * @see #fromOptionalClasspath(ClassLoader, String)
     * @since 1.0.0
     */
    public static PropertiesConfigSource fromOptionalClasspath(String resource) {
        return fromOptionalClasspath(contextLoader(), resource);
    }

    /**
     * Reads a resource if the loader provides a URL or stream. Failures
     * opening a supplied URL or reading a stream propagate as usual.
     *
     * @param loader   the caller-owned class loader
     * @param resource the class path resource name
     * @return an optional resource source
     * @throws IllegalArgumentException if the resource name is invalid
     * @since 1.0.0
     */
    public static PropertiesConfigSource fromOptionalClasspath(ClassLoader loader, String resource) {
        return classpath(loader, resource, true);
    }

    /**
     * Creates a source named {@code Classpath Properties}. Each origin records
     * the supplied name as its {@code resource} attribute. The caller retains
     * ownership of the class loader. Each load resolves the resource anew
     * and rejects file system directories and JAR directory entries.
     *
     * @param loader class loader to search, including resources inside JARs
     * @param resource class path resource name with an optional leading slash
     * @return a class path source
     * @throws NullPointerException if either argument is null
     * @throws IllegalArgumentException if the name is empty, ends with a slash or contains consecutive slashes
     */
    public static PropertiesConfigSource fromClasspath(ClassLoader loader, String resource) {
        return classpath(loader, resource, false);
    }

    private static PropertiesConfigSource classpath(ClassLoader loader, String resource, boolean optional) {
        requireNonNull(loader, "loader");
        requireNonNull(resource, "resource");
        if (resource.isEmpty() || resource.endsWith("/") || resource.contains("//")) {
            throw new IllegalArgumentException("Invalid class path resource name: " + resource);
        }
        String path = resource.startsWith("/") ? resource.substring(1) : resource;
        return new PropertiesConfigSource("Classpath Properties", Map.of("resource", resource),
            () -> openResource(loader, path, resource, optional));
    }

    private static InputStream openResource(ClassLoader loader, String path, String resource, boolean optional)
        throws IOException {
        URL url = loader.getResource(path);
        if (url == null) {
            // Some loaders provide streams without exposing resource URLs.
            InputStream input = loader.getResourceAsStream(path);
            if (input == null) {
                if (optional) return InputStream.nullInputStream();
                throw new FileNotFoundException("Resource not found: " + resource);
            }
            return input;
        }
        if ("file".equals(url.getProtocol())) {
            try {
                Path file = Path.of(url.toURI());
                if (Files.isDirectory(file)) {
                    throw new IOException("Resource is a directory: " + resource);
                }
                return Files.newInputStream(file);
            } catch (URISyntaxException failure) {
                throw new IOException("Invalid file URL for resource: " + resource, failure);
            }
        }
        var connection = url.openConnection();
        if (connection instanceof JarURLConnection jar) {
            return openJarEntry(jar, resource);
        }
        return connection.getInputStream();
    }

    private static InputStream openJarEntry(JarURLConnection jar, String resource) throws IOException {
        // With caching disabled the entry stream closes the JAR. If opening
        // fails after connecting, there is no stream to take ownership of it.
        jar.setUseCaches(false);
        var archive = jar.getJarFile();
        try {
            var entry = jar.getJarEntry();
            if (entry == null || entry.isDirectory()) {
                throw new IOException("Resource is a directory: " + resource);
            }
            return jar.getInputStream();
        } catch (IOException | RuntimeException failure) {
            try (archive) {
                throw failure;
            }
        }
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
        try (var input = open()) {
            readProperties(input, properties);
        }

        var entries = LinkedHashMap.<String, ConfigEntry>newLinkedHashMap(properties.size());
        for (String key : properties.keyOrder) {
            var origin = ConfigOrigin.source(name, key, attributes);
            entries.put(key, new ConfigEntry(properties.getProperty(key), origin));
        }
        return Collections.unmodifiableMap(entries);
    }

    private InputStream open() throws IOException {
        try {
            return opener.open();
        } catch (IllegalArgumentException failure) {
            throw new IOException("Cannot open " + name + ": " + attributes, failure);
        }
    }

    private void readProperties(InputStream input, OrderedProperties properties) throws IOException {
        var reader = new BufferedReader(new InputStreamReader(input, UTF_8.newDecoder()));
        try {
            reader.mark(1);
            int first = reader.read();
            if (first == -1) return;
            if (first != '\uFEFF') {
                reader.reset();
            }
            properties.load(reader);
        } catch (CharacterCodingException | IllegalArgumentException failure) {
            throw new IOException("Invalid " + name + " content: " + attributes, failure);
        }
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
