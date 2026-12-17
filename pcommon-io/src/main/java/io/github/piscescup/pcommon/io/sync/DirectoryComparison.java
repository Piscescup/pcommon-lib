package io.github.piscescup.pcommon.io.sync;

import io.github.piscescup.pcommon.io.PathUtils;
import io.github.piscescup.pcommon.io.file.FileQuery;
import io.github.piscescup.pcommon.io.watch.DirectorySnapshot;
import io.github.piscescup.pcommon.io.watch.FileChangeSet;
import io.github.piscescup.pcommon.io.watch.FileSnapshot;
import io.github.piscescup.pcommon.io.watch.SnapshotMode;

import java.io.IOException;
import java.nio.file.FileSystem;
import java.nio.file.FileSystemException;
import java.nio.file.Path;
import java.util.*;

import static java.util.Objects.requireNonNull;

/**
 * Compares relative paths across directory roots. Regular files use the
 * selected snapshot policy. Directories match by path and type, ignoring
 * provider-specific sizes and modification times. Empty directories count.
 * All result paths are relative paths on the right-hand file system.
 *
 * <pre>{@code
 * var comparison = DirectoryComparison.compare(source, backup);
 * var missingFromBackup = comparison.onlyInLeft();
 * var differentContents = comparison.modified();
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class DirectoryComparison {
    private final FileChangeSet changes;
    private final Set<Path> unchanged;

    private DirectoryComparison(FileChangeSet changes, Set<Path> unchanged) {
        this.changes = changes;
        this.unchanged = Collections.unmodifiableSet(unchanged);
    }

    /**
     * Compares two complete trees using SHA-256 for file contents.
     *
     * @param left  the first directory
     * @param right the second directory
     * @return the differences and matching entries
     * @throws IOException if traversal fails or an entry is unsupported
     */
    public static DirectoryComparison compare(Path left, Path right) throws IOException {
        return compare(left, right, SnapshotMode.SHA_256);
    }

    /**
     * Compares complete trees. Symbolic links and special files are rejected.
     * Metadata comparison can miss changes with the same length and timestamp.
     *
     * @param left  the first directory
     * @param right the second directory
     * @param mode  the comparison policy for regular files
     * @return the differences and matching entries
     * @throws IOException if traversal fails or an entry is unsupported
     */
    public static DirectoryComparison compare(Path left, Path right, SnapshotMode mode) throws IOException {
        requireNonNull(mode, "mode");
        var first = FileQuery.from(left).recursive().snapshot(mode);
        var second = FileQuery.from(right).recursive().snapshot(mode);
        return compare(first, second);
    }

    /**
     * Compares previously captured selections without reading either tree.
     * Unlike {@link DirectorySnapshot#diff}, the roots may differ. Use query
     * filters before capture to restrict the comparison to selected entries.
     *
     * @param left  the first snapshot
     * @param right the second snapshot
     * @return the differences and matching entries
     * @throws IllegalArgumentException if the snapshot modes differ
     * @throws IOException              if a name cannot be mapped uniquely or an entry is a link or special file
     */
    public static DirectoryComparison compare(DirectorySnapshot left, DirectorySnapshot right) throws IOException {
        if (left.mode() != right.mode()) throw new IllegalArgumentException("Snapshot modes must match");
        var keys = right.root().getFileSystem();
        return between(index(left, keys), index(right, keys));
    }

    static Map<Path, FileSnapshot> index(DirectorySnapshot snapshot, FileSystem keys) throws IOException {
        var entries = new LinkedHashMap<Path, FileSnapshot>();
        Path base = keys.getPath("");
        for (var entry : snapshot.entries().entrySet()) {
            var info = entry.getValue();
            if (!info.regularFile() && !info.directory()) {
                throw new FileSystemException(info.path().toString(), null, "Expected a regular file or directory");
            }
            var key = PathUtils.resolveRelative(base, entry.getKey());
            if (entries.putIfAbsent(key, snapshot.file(entry.getKey()).orElseThrow()) != null) {
                throw new FileSystemException(key.toString(), null, "Names collide on the destination file system");
            }
        }
        return entries;
    }

    static DirectoryComparison between(Map<Path, FileSnapshot> left, Map<Path, FileSnapshot> right) {
        var removed = new LinkedHashSet<>(left.keySet());
        removed.removeAll(right.keySet());
        var added = new LinkedHashSet<Path>();
        var different = new LinkedHashSet<Path>();
        var same = new LinkedHashSet<Path>();
        right.forEach((path, current) -> {
            var previous = left.get(path);
            if (previous == null) {
                added.add(path);
            } else if ((previous.info().directory() && current.info().directory()) || previous.sameState(current)) {
                same.add(path);
            } else {
                different.add(path);
            }
        });
        return new DirectoryComparison(new FileChangeSet(added, different, removed), same);
    }

    /**
     * {@return paths present only in the left tree}
     */
    public Set<Path> onlyInLeft() {
        return changes.deleted();
    }

    /**
     * {@return paths present only in the right tree}
     */
    public Set<Path> onlyInRight() {
        return changes.created();
    }

    /**
     * {@return common paths whose entry types or file states differ}
     */
    public Set<Path> modified() {
        return changes.modified();
    }

    /**
     * {@return common paths that match under the selected policy}
     */
    public Set<Path> unchanged() {
        return unchanged;
    }

    /**
     * {@return whether both trees have matching paths, types and file states}
     */
    public boolean isIdentical() {
        return changes.isEmpty();
    }

    /**
     * {@return the changes from left to right, with right-only paths classified as created}
     */
    public FileChangeSet changes() {
        return changes;
    }
}
