package io.github.piscescup.pcommon.io.archive;

import io.github.piscescup.pcommon.io.PathUtils;
import io.github.piscescup.pcommon.io.file.FileInfo;

import java.io.IOException;
import java.nio.file.*;
import java.util.Locale;
import java.util.zip.ZipException;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;

/**
 * Shared checks for portable ZIP names and directory ancestry. Names are
 * validated before conversion to a platform path so separators and device
 * names have the same meaning on every host.
 *
 * @implNote Filesystem checks use no-follow metadata, including the Windows
 * junction checks in {@link FileInfo}. Trees must remain stable while in use.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
final class ZipPaths {
    static final int MAX_NAME_BYTES = 4096;
    private static final int MAX_DEPTH = 128;

    private ZipPaths() {
    }

    /**
     * Resolves a portable entry name strictly below an absolute root.
     *
     * @param root the normalized directory root
     * @param name the archive name, optionally ending in a directory slash
     * @return a normalized child path
     * @throws IOException if a component is unsafe or unrepresentable
     */
    static Path resolve(Path root, String name) throws IOException {
        if (name.length() > MAX_NAME_BYTES || name.getBytes(UTF_8).length > MAX_NAME_BYTES) {
            throw new ZipException("ZIP entry name too long");
        }
        String value = name.endsWith("/") ? name.substring(0, name.length() - 1) : name;
        // Reject drive-relative names before calling Path.toAbsolutePath:
        // resolving an unavailable Windows drive can otherwise raise IOError.
        if (value.indexOf(':') >= 0 || value.indexOf('\\') >= 0) {
            throw new ZipException("Drive names and backslashes are forbidden");
        }
        String[] parts = value.split("/", -1);
        if (parts.length > MAX_DEPTH) throw new ZipException("ZIP entry path too deep");
        Path path;
        try {
            path = root.resolve(value);
        } catch (InvalidPathException e) {
            throw new IOException("Unrepresentable ZIP entry path", e);
        }
        if (!path.equals(path.normalize()) || !PathUtils.isSubPath(root, path)) {
            throw new ZipException("ZIP path escapes destination");
        }
        for (String part : parts) {
            if (part.isEmpty() || part.endsWith(".") || part.endsWith(" ") || deviceName(part)) {
                throw new ZipException("Invalid ZIP path component");
            }
            for (int i = 0; i < part.length(); i++) {
                char c = part.charAt(i);
                if (Character.isISOControl(c) || "*?\"<>|".indexOf(c) >= 0) {
                    throw new ZipException("Invalid ZIP path character");
                }
            }
        }
        return path;
    }

    private static boolean deviceName(String component) {
        int dot = component.indexOf('.');
        String base = (dot < 0 ? component : component.substring(0, dot)).stripTrailing().toUpperCase(Locale.ROOT);
        return switch (base) {
            case "CON", "PRN", "AUX", "NUL", "CONIN$", "CONOUT$" -> true;
            default -> base.length() == 4 && (base.startsWith("COM") || base.startsWith("LPT"))
                && "0123456789¹²³".indexOf(base.charAt(3)) >= 0;
        };
    }

    /**
     * Checks every existing directory from the filesystem root down.
     * Missing components are allowed for a future destination.
     *
     * @param path the normalized absolute directory path
     * @throws IOException if an existing component is not a plain directory
     */
    static void checkDirectory(Path path) throws IOException {
        Path current = path.getRoot();
        for (Path component : path) {
            current = current.resolve(component);
            if (Files.notExists(current, NOFOLLOW_LINKS)) return;
            if (!FileInfo.read(current).directory()) throw new NotDirectoryException(current.toString());
        }
    }

    // The first directory changed when the writer creates missing parents
    // or stages a file in an existing destination directory.
    static Path existingParent(Path path) throws IOException {
        Path parent = path.getParent();
        while (Files.notExists(parent, NOFOLLOW_LINKS)) {
            if (parent.getParent() == null) throw new NoSuchFileException(parent.toString());
            parent = parent.getParent();
        }
        return parent;
    }

    /**
     * Validates a destination without following a link or replacing a file.
     *
     * @param path      the target location
     * @param directory whether the entry denotes a directory
     * @throws IOException if the path is unsafe or already occupied by a file
     */
    static void checkTarget(Path path, boolean directory) throws IOException {
        checkDirectory(directory ? path : path.getParent());
        if (!directory && !Files.notExists(path, NOFOLLOW_LINKS)) {
            throw new FileAlreadyExistsException(path.toString());
        }
    }
}
