package io.github.piscescup.pcommon.io;

import io.github.piscescup.pcommon.io.exception.SizeLimitExceededException;
import io.github.piscescup.pcommon.io.size.DataSize;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.Objects.requireNonNull;

/**
 * Reads resources from class directories and JARs without converting resource
 * URLs to file paths. Name-only methods use the thread context class loader,
 * or the system loader if the context loader is null. Names use forward slashes.
 *
 * <p>Callers close streams returned by {@code open}. All read methods close
 * the stream they open, including when decoding or checking the size fails.
 *
 * <pre>{@code
 * String license = ResourceUtils.readUtf8("/META-INF/LICENSE", DataSize.ofKibibytes(64));
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class ResourceUtils {
    private ResourceUtils() {
    }

    /**
     * Opens a resource at the root of the context class path.
     *
     * @param name the resource name with an optional leading slash
     * @return a stream owned by the caller
     * @throws FileNotFoundException if the resource cannot be opened
     */
    public static InputStream open(String name) throws FileNotFoundException {
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        return open(loader == null ? ClassLoader.getSystemClassLoader() : loader, name);
    }

    /**
     * Opens a resource from a specified class loader.
     *
     * @param loader the class loader to search
     * @param name   the resource name with an optional leading slash
     * @return a stream owned by the caller
     * @throws FileNotFoundException if the resource cannot be opened
     */
    public static InputStream open(ClassLoader loader, String name) throws FileNotFoundException {
        requireNonNull(loader, "loader");
        requireNonNull(name, "name");
        String path = name.startsWith("/") ? name.substring(1) : name;
        return requireResource(loader.getResourceAsStream(path), name);
    }

    /**
     * Opens a resource relative to a class using {@link Class#getResourceAsStream(String)}.
     *
     * @param anchor the class whose package supplies the base location
     * @param name   a package-relative name or an absolute name starting with a slash
     * @return a stream owned by the caller
     * @throws FileNotFoundException if the resource cannot be opened
     */
    public static InputStream open(Class<?> anchor, String name) throws FileNotFoundException {
        requireNonNull(anchor, "anchor");
        return requireResource(anchor.getResourceAsStream(requireNonNull(name, "name")), name);
    }

    private static InputStream requireResource(InputStream input, String name) throws FileNotFoundException {
        if (input == null) throw new FileNotFoundException("Resource not found: " + name);
        return input;
    }

    /**
     * Reads a complete class path resource into memory.
     *
     * @param name the resource name
     * @return the resource contents
     * @throws IOException if the resource cannot be opened, read or closed
     */
    public static byte[] readBytes(String name) throws IOException {
        try (var input = open(name)) {
            return IOUtils.readBytes(input);
        }
    }

    /**
     * Reads a complete class path resource up to a byte limit.
     *
     * @param name  the resource name
     * @param limit the maximum permitted size
     * @return the resource contents
     * @throws SizeLimitExceededException if the resource exceeds the limit
     * @throws IOException                if the resource cannot be opened, read or closed
     */
    public static byte[] readBytes(String name, DataSize limit) throws IOException {
        requireNonNull(limit, "limit");
        try (var input = open(name)) {
            return IOUtils.readBytes(input, limit);
        }
    }

    /**
     * Reads a UTF-8 class path resource.
     *
     * @param name the resource name
     * @return the decoded text
     * @throws IOException if reading or decoding fails
     */
    public static String readUtf8(String name) throws IOException {
        return readString(name, UTF_8);
    }

    /**
     * Reads a UTF-8 class path resource up to a byte limit.
     *
     * @param name  the resource name
     * @param limit the maximum encoded size
     * @return the decoded text
     * @throws SizeLimitExceededException if the resource exceeds the limit
     * @throws IOException                if reading or decoding fails
     */
    public static String readUtf8(String name, DataSize limit) throws IOException {
        return readString(name, UTF_8, limit);
    }

    /**
     * Reads a text resource using an explicit charset.
     *
     * @param name    the resource name
     * @param charset the resource encoding
     * @return the decoded text
     * @throws IOException if reading or decoding fails
     */
    public static String readString(String name, Charset charset) throws IOException {
        requireNonNull(charset, "charset");
        try (var input = open(name)) {
            return IOUtils.readString(input, charset);
        }
    }

    /**
     * Reads a text resource using an explicit charset and a byte limit.
     *
     * @param name    the resource name
     * @param charset the resource encoding
     * @param limit   the maximum encoded size
     * @return the decoded text
     * @throws SizeLimitExceededException if the resource exceeds the limit
     * @throws IOException                if reading or decoding fails
     */
    public static String readString(String name, Charset charset, DataSize limit) throws IOException {
        requireNonNull(charset, "charset");
        requireNonNull(limit, "limit");
        try (var input = open(name)) {
            return IOUtils.readString(input, charset, limit);
        }
    }
}
