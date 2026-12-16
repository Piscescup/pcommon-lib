package io.github.piscescup.pcommon.io.watch;

/**
 * Determines how a snapshot detects changes at an existing path.
 *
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
