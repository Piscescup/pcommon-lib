package io.github.piscescup.pcommon.io.file;

import io.github.piscescup.pcommon.io.FilenameUtils;
import io.github.piscescup.pcommon.io.size.DataSize;

import java.io.IOException;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Instant;

import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static java.nio.file.StandardOpenOption.READ;
import static java.util.Objects.requireNonNull;

/**
 * Immutable metadata for a single directory entry at the time of inspection.
 * Accessors perform no I/O. The path can change or disappear after the read.
 *
 * @param path             the path as visited
 * @param size             the reported byte length, provider-specific for non-regular files
 * @param creationTime     the creation time reported by the file system
 * @param lastModifiedTime the last modification time
 * @param directory        whether this entry is an ordinary directory, excluding junctions
 * @param symbolicLink     whether this entry is a symbolic link
 * @param regularFile      whether this entry is a regular file
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public record FileInfo(
    Path path,
    DataSize size,
    Instant creationTime,
    Instant lastModifiedTime,
    boolean directory,
    boolean symbolicLink,
    boolean regularFile
) {
    /**
     * Validates the required metadata of a snapshot.
     *
     * @throws IllegalArgumentException if more than one entry type is selected
     */
    public FileInfo {
        requireNonNull(path, "path");
        requireNonNull(size, "size");
        requireNonNull(creationTime, "creationTime");
        requireNonNull(lastModifiedTime, "lastModifiedTime");
        if ((regularFile && (directory || symbolicLink)) || (directory && symbolicLink)) {
            throw new IllegalArgumentException("Entry types are mutually exclusive");
        }
    }

    /**
     * Describes a directory, symbolic link or ordinary file. Use the full
     * constructor to represent special files.
     *
     * @param path             the entry path
     * @param size             the reported byte length
     * @param creationTime     the creation time
     * @param lastModifiedTime the modification time
     * @param directory        whether this is a directory
     * @param symbolicLink     whether this is a link
     * @throws IllegalArgumentException if the entry is both a directory and a link
     */
    public FileInfo(Path path, DataSize size, Instant creationTime, Instant lastModifiedTime,
                    boolean directory, boolean symbolicLink) {
        this(path, size, creationTime, lastModifiedTime, directory, symbolicLink, !directory && !symbolicLink);
    }

    /**
     * Reads basic attributes in one operation without following the final link.
     *
     * @param path the entry to inspect
     * @return a snapshot of the entry
     * @throws IOException if its attributes cannot be read
     */
    public static FileInfo read(Path path) throws IOException {
        return from(path, Files.readAttributes(path, BasicFileAttributes.class, NOFOLLOW_LINKS));
    }

    static FileInfo from(Path path, BasicFileAttributes attributes) {
        // The Windows provider reports junctions as both directories and
        // special entries, even with NOFOLLOW_LINKS. Never descend into them.
        boolean directory = attributes.isDirectory() && !attributes.isOther();
        return new FileInfo(path, DataSize.ofBytes(attributes.size()), attributes.creationTime().toInstant(),
            attributes.lastModifiedTime().toInstant(), directory, attributes.isSymbolicLink(),
            attributes.isRegularFile());
    }

    static SeekableByteChannel openRegularFile(Path path) throws IOException {
        if (!Files.readAttributes(path, BasicFileAttributes.class, NOFOLLOW_LINKS).isRegularFile()) {
            throw new FileSystemException(path.toString(), null, "Expected a regular file");
        }
        // The JDK ZIP provider exposes regular entries and rejects link options on open.
        if (path.getFileSystem().provider().getScheme().equalsIgnoreCase("jar")) {
            return Files.newByteChannel(path, READ);
        }
        return Files.newByteChannel(path, READ, NOFOLLOW_LINKS);
    }

    /**
     * {@return the final component, or an empty string for a file system root}
     */
    public String name() {
        Path name = path.getFileName();
        return name == null ? "" : name.toString();
    }

    /**
     * {@return the final extension without its leading dot, or an empty string if absent}
     */
    public String extension() {
        return FilenameUtils.extension(name());
    }
}
