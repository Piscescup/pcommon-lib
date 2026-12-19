package io.github.piscescup.pcommon.io.file;

import java.io.Closeable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static java.util.Objects.requireNonNull;

/**
 * Resource owner for a single temporary file deleted on {@link #close()}.
 *
 * <p>Files are created via {@link Files#createTempFile(String, String, java.nio.file.attribute.FileAttribute[])}
 * or {@link Files#createTempFile(Path, String, String, java.nio.file.attribute.FileAttribute[])}.
 * Close any streams or channels using {@link #path()} before closing this
 * owner so deletion can succeed on platforms that lock open files.
 *
 * <p>{@link #close()} calls {@link Files#deleteIfExists(Path)} and records
 * completion only after deletion succeeds; if deletion throws an
 * {@link IOException}, the caller may retry by invoking {@link #close()} again.
 * Repeated calls after a successful close are no-ops. {@link #path()} always
 * returns the original path, even after deletion.
 *
 * <p>Instances are not thread-safe; coordinate concurrent access externally.
 *
 * <pre>{@code
 * try (var temp = TempFile.create("upload-")) {
 *     Files.writeString(temp.path(), "payload");
 *     // process temp.path()
 * }
 * }</pre>
 *
 * @see TempDirectory
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class TempFile implements Closeable {
    private final Path path;
    private boolean closed;

    private TempFile(Path path) {
        this.path = path;
    }

    /**
     * Creates a file with the default temporary suffix in the system temp directory.
     *
     * @param prefix the filename prefix
     * @return the file owner
     * @throws IOException if creation fails
     */
    public static TempFile create(String prefix) throws IOException {
        return new TempFile(Files.createTempFile(requireNonNull(prefix, "prefix"), null));
    }

    /**
     * Creates a temporary file in an existing directory.
     *
     * @param directory the parent directory
     * @param prefix    the filename prefix
     * @param suffix    the filename suffix
     * @return the file owner
     * @throws IOException if creation fails
     */
    public static TempFile create(Path directory, String prefix, String suffix) throws IOException {
        requireNonNull(prefix, "prefix");
        requireNonNull(suffix, "suffix");
        return new TempFile(Files.createTempFile(directory, prefix, suffix));
    }

    /**
     * {@return the original path, even after deletion}
     */
    public Path path() {
        return path;
    }

    /**
     * Deletes the file if present. Repeated calls after success have no effect.
     *
     * @throws IOException if deletion fails
     */
    @Override
    public void close() throws IOException {
        if (closed) return;
        Files.deleteIfExists(path);
        closed = true;
    }
}
