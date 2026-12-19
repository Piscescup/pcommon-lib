package io.github.piscescup.pcommon.io.sync;

import io.github.piscescup.pcommon.io.size.DataSize;
import io.github.piscescup.pcommon.io.watch.FileChangeSet;

import static java.util.Objects.requireNonNull;

/**
 * Immutable result of a one-way directory synchronization.
 *
 * <p>Paths in {@code changes} are normalized relative destination entries,
 * including empty directories and excluding the destination root itself. Both
 * {@code changes} and {@code bytesCopied} must be non-null (otherwise
 * {@link NullPointerException} is thrown). When {@code dryRun} is {@code true},
 * {@code bytesCopied} must equal {@link DataSize#ZERO} or
 * {@link IllegalArgumentException} is thrown.
 *
 * <p>Instances are immutable and thread-safe.
 *
 * <pre>{@code
 * SyncResult plan = DirectorySynchronizer.sync(source, target,
 *     SyncOptions.builder().dryRun(true).build());
 * if (plan.dryRun() && plan.changes().hasChanges()) {
 *     var additions = plan.changes().created();
 * }
 * }</pre>
 *
 * @param changes     the applied changes, or the planned changes for a dry run
 * @param bytesCopied the total bytes written to files, always zero for a dry run
 * @param dryRun      whether the operation was a read-only preview
 * @see DirectorySynchronizer
 * @see SyncOptions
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
