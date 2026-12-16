package io.github.piscescup.pcommon.io.file;

import io.github.piscescup.pcommon.io.FileUtils;

import java.io.Closeable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static java.util.Objects.requireNonNull;

/**
 * Owns a new temporary directory and its contents. Closing deletes the tree
 * without following symbolic links. Keep the directory reserved for this
 * owner until it has been closed.
 *
 * <pre>{@code
 * try (var temp = TempDirectory.create("pcommon-")) {
 *     FileUtils.writeUtf8(temp.resolve("data.txt"), "hello");
 * }
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class TempDirectory implements Closeable {
    private final Path path;
    private boolean closed;

    private TempDirectory(Path path) {
        this.path = path;
    }

    /**
     * Creates a directory in the default temporary location.
     *
     * @param prefix the directory name prefix
     * @return the directory owner
     * @throws IOException if creation fails
     */
    public static TempDirectory create(String prefix) throws IOException {
        return new TempDirectory(Files.createTempDirectory(requireNonNull(prefix, "prefix")));
    }

    /**
     * Creates a directory under an existing parent.
     *
     * @param parent the parent directory
     * @param prefix the directory name prefix
     * @return the directory owner
     * @throws IOException if creation fails
     */
    public static TempDirectory create(Path parent, String prefix) throws IOException {
        return new TempDirectory(Files.createTempDirectory(parent, requireNonNull(prefix, "prefix")));
    }

    /**
     * {@return the original directory path, even after deletion}
     */
    public Path path() {
        return path;
    }

    /**
     * Resolves a relative child lexically. This does not inspect symbolic links.
     *
     * @param name a relative child path
     * @return the normalized child path
     * @throws IllegalArgumentException if the name has a root or escapes the directory
     * @throws IllegalStateException    if this owner has closed
     */
    public Path resolve(String name) {
        if (closed) throw new IllegalStateException("Temporary directory closed");
        Path relative = path.getFileSystem().getPath(name).normalize();
        if (relative.getRoot() != null || relative.toString().isEmpty() || relative.startsWith("..")) {
            throw new IllegalArgumentException("Expected a relative child path");
        }
        return path.resolve(relative);
    }

    /**
     * Deletes the directory tree, allowing a retry after a failed deletion.
     *
     * @throws IOException if deletion fails
     */
    @Override
    public void close() throws IOException {
        if (closed) return;
        FileUtils.deleteRecursively(path);
        closed = true;
    }
}
