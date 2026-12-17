package io.github.piscescup.pcommon.io;

import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Optional;

import static java.util.Objects.requireNonNull;

/**
 * Lexical path operations. Comparisons use normalized absolute paths without
 * resolving symbolic links or testing existence. They do not establish where
 * a file access through a link will lead.
 *
 * <pre>{@code
 * Path file = Path.of("config", "app.json");
 * PathUtils.replaceExtension(file, "yaml"); // config/app.yaml
 * PathUtils.appendSuffix(file, "-old");      // config/app-old.json
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class PathUtils {
    private PathUtils() {
    }

    /**
     * Tests whether the second path is strictly below the first.
     * The same path and paths on different file systems do not qualify.
     *
     * @param parent the candidate ancestor
     * @param child  the candidate descendant
     * @return whether the normalized child has the parent as a proper prefix
     */
    public static boolean isSubPath(Path parent, Path child) {
        Path base = absolute(parent);
        Path candidate = absolute(child);
        return base.getFileSystem() == candidate.getFileSystem()
            && !candidate.equals(base) && candidate.startsWith(base);
    }

    /**
     * Finds the deepest normalized absolute path that contains both paths.
     * Either argument may itself be the answer.
     *
     * @param first  the first path
     * @param second the second path
     * @return the common ancestor, empty for unrelated roots or file systems
     */
    public static Optional<Path> commonAncestor(Path first, Path second) {
        Path ancestor = absolute(first);
        Path other = absolute(second);
        if (ancestor.getFileSystem() != other.getFileSystem()) return Optional.empty();
        while (ancestor != null && !other.startsWith(ancestor)) ancestor = ancestor.getParent();
        return Optional.ofNullable(ancestor);
    }

    private static Path absolute(Path path) {
        return requireNonNull(path, "path").toAbsolutePath().normalize();
    }

    /**
     * Changes the extension of the last component.
     *
     * @param path      the path to transform
     * @param extension the replacement extension, or empty to remove it
     * @return a sibling path with the updated name
     * @throws IllegalArgumentException if the name or extension is invalid
     * @see FilenameUtils#changeExtension(String, String)
     */
    public static Path replaceExtension(Path path, String extension) {
        return resolveSibling(path, FilenameUtils.changeExtension(filename(path), extension));
    }

    /**
     * Inserts a suffix just before the final extension, appending it to
     * the name when the extension is absent.
     *
     * @param path   the path to transform
     * @param suffix the literal suffix
     * @return a sibling path with the suffixed name
     * @throws IllegalArgumentException if the resulting name is invalid
     */
    public static Path appendSuffix(Path path, String suffix) {
        String name = filename(path);
        String stem = FilenameUtils.removeExtension(name);
        return resolveSibling(path, stem + requireNonNull(suffix, "suffix") + name.substring(stem.length()));
    }

    /**
     * Resolves a single sibling name on the original file system.
     *
     * @param path the original path
     * @param name a single component other than {@code .} or {@code ..}
     * @return the resolved sibling
     * @throws IllegalArgumentException if the path lacks a filename or the replacement
     *                                  contains a root, a slash or a backslash
     */
    public static Path resolveSibling(Path path, String name) {
        filename(path);
        requireNonNull(name, "name");
        Path sibling = path.getFileSystem().getPath(name);
        if (sibling.getRoot() != null || sibling.getNameCount() != 1 || name.isEmpty()
            || name.equals(".") || name.equals("..") || name.indexOf('/') >= 0 || name.indexOf('\\') >= 0) {
            throw new IllegalArgumentException("Expected a single sibling name");
        }
        return path.resolveSibling(sibling);
    }

    /**
     * Resolves a normalized relative entry path, translating each individual
     * name to the destination file system if necessary. A name must still be
     * a single component with the same spelling after translation. This is
     * a lexical check and does not inspect links along the resolved path.
     *
     * @param directory the destination directory
     * @param entry     a nonempty relative path, possibly from another provider
     * @return the corresponding path under the destination
     * @throws IllegalArgumentException if the entry is rooted, empty or contains dot or parent components
     * @throws IOException              if a name cannot be represented on the destination file system
     */
    public static Path resolveRelative(Path directory, Path entry) throws IOException {
        requireNonNull(directory, "directory");
        if (entry.getRoot() != null || entry.toString().isEmpty() || entry.startsWith("..")
            || !entry.equals(entry.normalize())) {
            throw new IllegalArgumentException("Expected a normalized relative entry path");
        }
        if (directory.getFileSystem() == entry.getFileSystem()) return directory.resolve(entry);
        Path result = directory;
        try {
            for (var component : entry) {
                String name = component.toString();
                Path child = directory.getFileSystem().getPath(name);
                if (child.getRoot() != null || child.getNameCount() != 1 || !name.equals(child.toString())) {
                    throw new IOException("Cannot represent path component: " + name);
                }
                result = result.resolve(child);
            }
        } catch (InvalidPathException e) {
            throw new IOException("Cannot represent path: " + entry, e);
        }
        return result;
    }

    static String filename(Path path) {
        Path name = requireNonNull(path, "path").getFileName();
        if (name == null || name.toString().isEmpty() || name.toString().equals(".") || name.toString().equals("..")) {
            throw new IllegalArgumentException("Expected a path ending in a filename");
        }
        return name.toString();
    }

    /**
     * {@return the directory identified by the {@code user.home} property}
     */
    public static Path homeDirectory() {
        return Path.of(System.getProperty("user.home"));
    }

    /**
     * {@return the directory identified by the {@code java.io.tmpdir} property}
     */
    public static Path tempDirectory() {
        return Path.of(System.getProperty("java.io.tmpdir"));
    }

    /**
     * {@return the normalized absolute working directory of the default file system}
     */
    public static Path workingDirectory() {
        return absolute(Path.of(""));
    }
}
