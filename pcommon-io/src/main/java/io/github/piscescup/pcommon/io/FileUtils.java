package io.github.piscescup.pcommon.io;

import io.github.piscescup.pcommon.io.exception.SizeLimitExceededException;
import io.github.piscescup.pcommon.io.file.AtomicFileWriter;
import io.github.piscescup.pcommon.io.file.FileInfo;
import io.github.piscescup.pcommon.io.file.FileQuery;
import io.github.piscescup.pcommon.io.size.DataSize;
import io.github.piscescup.pcommon.io.stream.BoundedInputStream;
import io.github.piscescup.pcommon.io.transfer.CopyOptions;
import io.github.piscescup.pcommon.io.transfer.CopyResult;

import java.io.IOException;
import java.nio.channels.Channels;
import java.nio.file.*;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Optional;

import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static java.nio.file.StandardOpenOption.APPEND;
import static java.nio.file.StandardOpenOption.CREATE;
import static java.util.Objects.requireNonNull;

/**
 * File operations on {@link Path}. Writes create missing parents. Ordinary
 * reads and writes follow symbolic links. Recursive operations visit link
 * entries without descending into their targets, including Windows junctions.
 *
 * <pre>{@code
 * Path settings = directory.resolve("config/app.txt");
 * FileUtils.writeAtomically(settings, "port=8080");
 * String text = FileUtils.readUtf8(settings, DataSize.ofKibibytes(4));
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class FileUtils {
    private FileUtils() {
    }

    /**
     * Reads a complete UTF-8 file.
     *
     * @param path the source file
     * @return the decoded text with line endings preserved
     * @throws IOException if reading or decoding fails
     */
    public static String readUtf8(Path path) throws IOException {
        return Files.readString(path);
    }

    /**
     * Reads a complete UTF-8 file with an inclusive byte limit. The limit
     * is checked while reading, even if the file grows.
     *
     * @param path  the source file
     * @param limit the maximum encoded size
     * @return the decoded text
     * @throws SizeLimitExceededException if the file exceeds the limit
     * @throws IOException                if reading or decoding fails
     */
    public static String readUtf8(Path path, DataSize limit) throws IOException {
        requireNonNull(limit, "limit");
        try (var input = Files.newInputStream(path)) {
            return IOUtils.readUtf8(input, limit);
        }
    }

    /**
     * Reads all bytes of a file into memory.
     *
     * @param path the source file
     * @return the file contents
     * @throws IOException if reading fails
     */
    public static byte[] readBytes(Path path) throws IOException {
        return Files.readAllBytes(path);
    }

    /**
     * Reads a complete file with an inclusive byte limit.
     *
     * @param path  the source file
     * @param limit the maximum permitted size
     * @return the file contents
     * @throws SizeLimitExceededException if the file exceeds the limit
     * @throws IOException                if reading fails
     */
    public static byte[] readBytes(Path path, DataSize limit) throws IOException {
        requireNonNull(limit, "limit");
        try (var input = Files.newInputStream(path)) {
            return IOUtils.readBytes(input, limit);
        }
    }

    /**
     * Ensures that the parent of the supplied path exists. The last
     * component is never created by this method.
     *
     * @param path the intended file path
     * @return the original path
     * @throws IOException if a directory cannot be created
     */
    public static Path ensureParentDirectory(Path path) throws IOException {
        Path parent = requireNonNull(path, "path").getParent();
        if (parent != null) Files.createDirectories(parent);
        return path;
    }

    /**
     * Creates or truncates a file and writes UTF-8 text.
     *
     * @param path the destination file
     * @param text the new contents
     * @return the destination path
     * @throws IOException if creation, encoding or writing fails
     */
    public static Path writeUtf8(Path path, CharSequence text) throws IOException {
        requireNonNull(text, "text");
        return Files.writeString(ensureParentDirectory(path), text);
    }

    /**
     * Appends UTF-8 text without adding a line separator, creating the file
     * if it is missing.
     *
     * @param path the destination file
     * @param text the text to append
     * @return the destination path
     * @throws IOException if creation, encoding or writing fails
     */
    public static Path appendUtf8(Path path, CharSequence text) throws IOException {
        requireNonNull(text, "text");
        return Files.writeString(ensureParentDirectory(path), text, CREATE, APPEND);
    }

    /**
     * Creates or truncates a file and writes its complete contents.
     *
     * @param path  the destination file
     * @param bytes the new contents
     * @return the destination path
     * @throws IOException if creation or writing fails
     */
    public static Path writeBytes(Path path, byte[] bytes) throws IOException {
        requireNonNull(bytes, "bytes");
        return Files.write(ensureParentDirectory(path), bytes);
    }

    /**
     * Stages UTF-8 text in the same directory and requires an atomic move.
     *
     * @param path the destination file
     * @param text the new contents
     * @return the destination path
     * @throws IOException if writing or atomic replacement fails
     * @see AtomicFileWriter
     */
    public static Path writeAtomically(Path path, CharSequence text) throws IOException {
        return AtomicFileWriter.to(path).write(text);
    }

    /**
     * Stages a binary file in the same directory and requires an atomic move.
     *
     * @param path  the destination file
     * @param bytes the new contents
     * @return the destination path
     * @throws IOException if writing or atomic replacement fails
     * @see AtomicFileWriter
     */
    public static Path writeAtomically(Path path, byte[] bytes) throws IOException {
        return AtomicFileWriter.to(path).write(bytes);
    }

    /**
     * Copies a file to a staged sibling, then atomically replaces the target.
     * Progress uses the initial source size as an estimate. Cancellation,
     * size-limit, digest verification and callback failures discard the staged output.
     *
     * @param source  the source file
     * @param target  the destination to create or replace
     * @param options the transfer settings
     * @return measurements for the byte transfer
     * @throws SizeLimitExceededException     if the source exceeds the configured limit
     * @throws java.io.InterruptedIOException if copying is cancelled
     * @throws IOException                    if copying, verification, callbacks or atomic replacement fail
     */
    public static CopyResult copy(Path source, Path target, CopyOptions options) throws IOException {
        requireNonNull(options, "options");
        var size = DataSize.ofBytes(Files.size(source));
        return AtomicFileWriter.to(target).writeAndGet(output -> {
            try (var input = Files.newInputStream(source)) {
                return IOUtils.copy(input, output, options, Optional.of(size));
            }
        });
    }

    /**
     * Atomically replaces the target with a byte range using default copy settings.
     * An offset at or beyond EOF produces an empty file.
     *
     * @param source the file to read
     * @param target the file to create or replace
     * @param offset the zero-based start position
     * @param length the maximum number of bytes to copy
     * @return measurements of the copied range
     * @throws IOException if reading, writing or replacing the file fails
     */
    public static CopyResult copyRange(Path source, Path target, DataSize offset, DataSize length)
        throws IOException {
        return copyRange(source, target, offset, length, CopyOptions.builder().build());
    }

    /**
     * Seeks to the offset and copies through the end of the range or EOF.
     * An offset at or beyond the initial EOF selects an empty range even
     * if the source grows. The byte limit, progress and digest apply only
     * to the selected range.
     * The target is replaced atomically after verification.
     *
     * @param source  the file to read
     * @param target  the file to create or replace
     * @param offset  the zero-based start position
     * @param length  the maximum number of bytes to copy
     * @param options transfer settings for the range
     * @return measurements of the copied range
     * @throws IOException if copying, verification or atomic replacement fails
     */
    public static CopyResult copyRange(Path source, Path target, DataSize offset, DataSize length, CopyOptions options)
        throws IOException {
        requireNonNull(source, "source");
        requireNonNull(offset, "offset");
        requireNonNull(length, "length");
        requireNonNull(options, "options");
        return AtomicFileWriter.to(target).writeAndGet(output -> {
            try (var channel = Files.newByteChannel(source)) {
                long size = channel.size();
                long start = Math.min(size, offset.toBytes());
                channel.position(start);
                var total = DataSize.ofBytes(Math.min(size - start, length.toBytes()));
                var window = new BoundedInputStream(Channels.newInputStream(channel),
                    start == size ? DataSize.ZERO : length);
                return IOUtils.copy(window, output, options, Optional.of(total));
            }
        });
    }

    /**
     * Creates an empty file if absent, or updates its last modification
     * time to the current instant without truncating it. A symbolic link
     * at the final path component is rejected.
     *
     * @param path the file to touch
     * @return the original path
     * @throws IOException if the file cannot be created or updated
     */
    public static Path touch(Path path) throws IOException {
        return touch(path, Instant.now());
    }

    /**
     * Sets the modification time of a regular file, creating it if absent.
     * A symbolic link at the final path component is rejected even if its
     * target is a regular file. The file system determines timestamp precision.
     *
     * @param path     the file to touch
     * @param modified the requested modification time
     * @return the original path
     * @throws IOException if the entry exists but is not a regular file, or the update fails
     */
    public static Path touch(Path path, Instant modified) throws IOException {
        requireNonNull(modified, "modified");
        ensureParentDirectory(path);
        try {
            Files.createFile(path);
        } catch (FileAlreadyExistsException e) {
            if (!Files.isRegularFile(path, NOFOLLOW_LINKS)) throw e;
        }
        return Files.setLastModifiedTime(path, FileTime.from(modified));
    }

    /**
     * Compares file bytes using {@link Files#mismatch(Path, Path)}.
     *
     * @param first  the first file
     * @param second the second file
     * @return whether there is no differing byte
     * @throws IOException if comparison fails
     */
    public static boolean contentEquals(Path first, Path second) throws IOException {
        return Files.mismatch(first, second) == -1;
    }

    /**
     * Checks whether a regular file has zero bytes or a directory has no
     * entries. Symbolic links are not followed.
     *
     * @param path a regular file or directory
     * @return whether the entry is empty
     * @throws IOException if the path is neither a regular file nor a directory, or inspection fails
     */
    public static boolean isEmpty(Path path) throws IOException {
        var info = FileInfo.read(path);
        if (info.regularFile()) return info.size().toBytes() == 0;
        if (!info.directory()) throw new NotDirectoryException(path.toString());
        try (var children = Files.newDirectoryStream(path)) {
            return !children.iterator().hasNext();
        } catch (DirectoryIteratorException e) {
            throw e.getCause();
        }
    }

    /**
     * Sums the logical size of every regular file under a directory.
     * Each hard link counts as a directory entry. Symbolic links, junctions and
     * directory metadata contribute zero bytes.
     *
     * @param directory the directory to traverse
     * @return the sum of the file sizes
     * @throws IOException         if the path is not a directory or traversal fails
     * @throws ArithmeticException if the total exceeds {@link Long#MAX_VALUE}
     */
    public static DataSize directorySize(Path directory) throws IOException {
        return FileQuery.from(directory).recursive().statistics().totalSize();
    }

    /**
     * Copies a file or tree to a new destination, preserving empty directories.
     * Symbolic links are copied as links when supported. Junctions and other
     * special files are rejected. Existing entries are never overwritten.
     * A failed copy may leave a partial destination.
     *
     * @param source the file, link or directory to copy
     * @param target the new root of the copy
     * @return the destination path
     * @throws FileAlreadyExistsException if the target already exists
     * @throws IOException                if the target is inside the source or copying fails
     */
    public static Path copyRecursively(Path source, Path target) throws IOException {
        requireNonNull(target, "target");
        var root = FileInfo.read(source);
        if (Files.exists(target, NOFOLLOW_LINKS)) throw new FileAlreadyExistsException(target.toString());
        if (root.directory() && source.getFileSystem() == target.getFileSystem()) {
            prepareCopyParent(source, target);
        } else {
            ensureParentDirectory(target);
        }
        copyEntry(root, target);
        if (root.directory()) {
            FileQuery.from(source).recursive().forEach(entry ->
                copyEntry(entry, PathUtils.resolveRelative(target, source.relativize(entry.path()))));
        }
        return target;
    }

    private static void copyEntry(FileInfo entry, Path target) throws IOException {
        if (entry.directory()) {
            Files.createDirectory(target);
        } else if (entry.regularFile() || entry.symbolicLink()) {
            Files.copy(entry.path(), target, NOFOLLOW_LINKS);
        } else {
            throw new FileSystemException(entry.path().toString(), null, "Unsupported file type");
        }
    }

    private static void prepareCopyParent(Path source, Path target) throws IOException {
        Path parent = target.toAbsolutePath().getParent();
        if (parent == null) return;
        if (PathUtils.isSubPath(source, target)) throw recursiveCopy(source, target);
        Path realSource = source.toRealPath();
        if (Files.notExists(parent)) {
            // Before mkdir, a missing component followed by ".." can conceal an alias.
            // Once the path exists, only its actual resolution accounts for symlinks.
            Path normalized = parent.normalize();
            if (insideSource(realSource, parent.getParent())
                || (!normalized.equals(parent) && insideSource(realSource, normalized))) {
                throw recursiveCopy(source, target);
            }
            Files.createDirectories(parent);
        }
        if (parent.toRealPath().startsWith(realSource)) throw recursiveCopy(source, target);
    }

    private static FileSystemException recursiveCopy(Path source, Path target) {
        return new FileSystemException(source.toString(), target.toString(), "Cannot copy a directory into itself");
    }

    private static boolean insideSource(Path realSource, Path ancestor) throws IOException {
        while (ancestor != null && Files.notExists(ancestor)) ancestor = ancestor.getParent();
        return ancestor != null && ancestor.toRealPath().startsWith(realSource);
    }

    /**
     * Deletes a file or a tree in post-order. A symbolic link or junction is removed
     * without deleting its target. A missing root is a no-op. If deletion
     * fails, earlier deletions are not rolled back.
     *
     * @param path the entry to delete
     * @return true if the root was deleted, false if it did not exist
     * @throws IllegalArgumentException for a file system root, an empty path or a final dot or dot-dot
     * @throws IOException              if traversal or deletion fails
     */
    public static boolean deleteRecursively(Path path) throws IOException {
        PathUtils.filename(path);
        if (path.toAbsolutePath().normalize().getParent() == null) {
            throw new IllegalArgumentException("Cannot delete a file system root");
        }
        if (Files.notExists(path, NOFOLLOW_LINKS)) return false;
        if (FileInfo.read(path).directory()) {
            // The unsorted query is depth-first. Once it leaves a directory
            // its stream is closed and all its children have been visited.
            var directories = new ArrayDeque<Path>();
            FileQuery.from(path).recursive().forEach(entry -> {
                Path parent = entry.path().getParent();
                while (!directories.isEmpty() && !directories.peek().equals(parent)) {
                    Files.delete(directories.pop());
                }
                if (entry.directory()) directories.push(entry.path());
                else Files.delete(entry.path());
            });
            while (!directories.isEmpty()) Files.delete(directories.pop());
        }
        Files.delete(path);
        return true;
    }
}
