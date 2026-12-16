package io.github.piscescup.pcommon.io;

import java.util.ArrayList;
import java.util.List;

import static java.util.Objects.requireNonNull;

/**
 * Lexical operations on filename strings. Both slash and backslash delimit
 * path components on every platform. Leading dots belong to the name, so
 * {@code .gitignore} has no extension and {@code .env.local} has one.
 *
 * <pre>{@code
 * FilenameUtils.extensions("dir.v1/archive.tar.gz");    // [tar, gz]
 * FilenameUtils.baseName("dir.v1/archive.tar.gz");      // "archive.tar"
 * FilenameUtils.changeExtension("dir.v1/a.txt", "md"); // "dir.v1/a.md"
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class FilenameUtils {
    private FilenameUtils() {
    }

    /**
     * Extracts the final path component.
     *
     * @param path a filename or path
     * @return the name, or an empty string for a trailing separator
     */
    public static String name(String path) {
        return path.substring(nameStart(path));
    }

    private static int nameStart(String path) {
        requireNonNull(path, "path");
        return Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\')) + 1;
    }

    private static int firstDot(String path) {
        int start = nameStart(path);
        while (start < path.length() && path.charAt(start) == '.') start++;
        return path.indexOf('.', start);
    }

    private static int lastDot(String path) {
        return firstDot(path) < 0 ? -1 : path.lastIndexOf('.');
    }

    /**
     * Extracts the last extension without a dot.
     *
     * @param path a filename or path
     * @return the extension, or an empty string if absent or the name ends in a dot
     */
    public static String extension(String path) {
        int dot = lastDot(path);
        return dot < 0 ? "" : path.substring(dot + 1);
    }

    /**
     * Extracts all nonempty extension components in order, ignoring leading
     * dots, adjacent separators and trailing dots.
     *
     * @param path a filename or path
     * @return an unmodifiable list of extension components
     */
    public static List<String> extensions(String path) {
        List<String> parts = new ArrayList<>();
        for (int dot = firstDot(path); dot >= 0; ) {
            int next = path.indexOf('.', dot + 1);
            int end = next < 0 ? path.length() : next;
            if (end > dot + 1) parts.add(path.substring(dot + 1, end));
            dot = next;
        }
        return List.copyOf(parts);
    }

    /**
     * Tests the final extension with a case-sensitive comparison.
     *
     * @param path      a filename or path
     * @param extension the extension with an optional leading dot, or empty for no extension
     * @return whether the extension matches
     */
    public static boolean hasExtension(String path, String extension) {
        requireNonNull(extension, "extension");
        return extension(path).equals(extension.startsWith(".") ? extension.substring(1) : extension);
    }

    /**
     * Removes the last extension or a trailing dot and retains the directory
     * prefix. Names consisting entirely of dots are unchanged.
     *
     * @param path a filename or path
     * @return the path without its final extension
     */
    public static String removeExtension(String path) {
        int dot = lastDot(path);
        return dot < 0 ? path : path.substring(0, dot);
    }

    /**
     * Extracts the name without its last extension.
     *
     * @param path a filename or path
     * @return the final component without the extension or a trailing dot
     */
    public static String baseName(String path) {
        return name(removeExtension(path));
    }

    /**
     * Replaces or appends an extension, retaining the directory prefix.
     * An empty extension removes the last extension.
     *
     * @param path      a path ending in a filename
     * @param extension the new extension, optionally starting with a dot
     * @return the updated path
     * @throws IllegalArgumentException for a missing filename, a path separator
     *                                  in the extension or an empty component in a nonempty extension
     */
    public static String changeExtension(String path, String extension) {
        requireNonNull(extension, "extension");
        String filename = name(path);
        if (filename.isEmpty() || filename.equals(".") || filename.equals("..")) {
            throw new IllegalArgumentException("Expected a filename");
        }
        if (extension.isEmpty()) return removeExtension(path);
        String value = extension.startsWith(".") ? extension.substring(1) : extension;
        if (value.isEmpty() || value.startsWith(".") || value.endsWith(".") || value.contains("..")
            || value.indexOf('/') >= 0 || value.indexOf('\\') >= 0) {
            throw new IllegalArgumentException("Invalid extension " + extension);
        }
        return removeExtension(path) + "." + value;
    }
}
