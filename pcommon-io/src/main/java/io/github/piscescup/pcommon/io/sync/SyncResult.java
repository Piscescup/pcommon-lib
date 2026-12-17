package io.github.piscescup.pcommon.io.sync;

import io.github.piscescup.pcommon.io.size.DataSize;
import io.github.piscescup.pcommon.io.watch.FileChangeSet;

import static java.util.Objects.requireNonNull;

/**
 * Result of a one-way synchronization. Changes refer to relative destination
 * entries, including empty directories and excluding the root itself.
 *
 * @param changes     the applied changes, or the planned changes for a dry run
 * @param bytesCopied the total bytes written to files, always zero for a dry run
 * @param dryRun      whether the operation was a read-only preview
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public record SyncResult(FileChangeSet changes, DataSize bytesCopied, boolean dryRun) {
    /**
     * Validates the change set and byte count.
     */
    public SyncResult {
        requireNonNull(changes, "changes");
        requireNonNull(bytesCopied, "bytesCopied");
        if (dryRun && !bytesCopied.equals(DataSize.ZERO)) {
            throw new IllegalArgumentException("A preview cannot copy bytes");
        }
    }
}
