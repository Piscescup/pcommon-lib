package io.github.piscescup.pcommon.io.watch;

/**
 * Policy determining how snapshots and synchronizers detect modifications at an
 * existing path.
 *
 * <p>{@link #METADATA} inspects only attributes (entry type, logical size, and
 * last modification time) without opening regular files. {@link #SHA_256}
 * hashes every matching regular file—even during {@link FileWatcher} rescans—so
 * content changes with preserved size and timestamp are detected while
 * timestamp-only changes to regular files are ignored.
 *
 * <p>Enum constants are immutable and thread-safe.
 *
 * <pre>{@code
 * DirectorySnapshot meta = FileQuery.from(dir).recursive().snapshot(SnapshotMode.METADATA);
 * DirectorySnapshot hashed = FileQuery.from(dir).recursive().snapshot(SnapshotMode.SHA_256);
 * }</pre>
 *
 * @see FileSnapshot
 * @see DirectorySnapshot
 * @see io.github.piscescup.pcommon.io.file.FileQuery#snapshot(SnapshotMode)
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public enum SnapshotMode {
    /**
     * Compares entry type, logical size and last modification time.
     */
    METADATA,
    /**
     * Compares SHA-256 digests for regular files and metadata for other entries.
     * Capturing this mode reads every matching regular file, even for a watcher.
     * A timestamp-only change to a regular file is ignored.
     */
    SHA_256
}
