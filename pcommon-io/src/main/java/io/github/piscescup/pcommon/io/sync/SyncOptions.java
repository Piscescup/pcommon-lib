package io.github.piscescup.pcommon.io.sync;

import io.github.piscescup.pcommon.io.watch.SnapshotMode;

import static java.util.Objects.requireNonNull;

/**
 * Immutable configuration for a one-way directory synchronization.
 *
 * <p>By default, {@link #builder()} selects {@link SnapshotMode#SHA_256} for
 * regular-file comparisons, preserves destination-only entries
 * ({@code deleteExtraneous == false}), and applies changes immediately
 * ({@code dryRun == false}). {@code snapshotMode} must be non-null; passing
 * {@code null} throws {@link NullPointerException}.
 *
 * <p>Instances are immutable and thread-safe.
 *
 * <pre>{@code
 * SyncOptions options = SyncOptions.builder()
 *     .snapshotMode(SnapshotMode.METADATA)
 *     .deleteExtraneous(true)
 *     .dryRun(true)
 *     .build();
 * SyncResult plan = DirectorySynchronizer.sync(source, target, options);
 * }</pre>
 *
 * @param snapshotMode     how to compare regular files
 * @param deleteExtraneous whether to remove destination-only entries after successful copies
 * @param dryRun           whether to report planned changes without writing
 * @see DirectorySynchronizer
 * @see SyncResult
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public record SyncOptions(SnapshotMode snapshotMode, boolean deleteExtraneous, boolean dryRun) {
    /**
     * Validates the comparison policy.
     */
    public SyncOptions {
        requireNonNull(snapshotMode, "snapshotMode");
    }

    /**
     * {@return a builder for a content-based update without deletions}
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Mutable builder for {@link SyncOptions} instances.
     *
     * <p>Changing settings after calling {@link #build()} leaves previously
     * built {@link SyncOptions} instances unchanged. This builder is not
     * thread-safe.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public static final class Builder implements io.github.piscescup.pcommon.contract.Builder<SyncOptions> {
        private SnapshotMode mode = SnapshotMode.SHA_256;
        private boolean deleteExtraneous;
        private boolean dryRun;

        private Builder() {
        }

        /**
         * Selects the file comparison policy. Metadata can miss equal-length
         * changes when the modification time is preserved.
         *
         * @param mode the snapshot mode
         * @return this builder
         */
        public Builder snapshotMode(SnapshotMode mode) {
            this.mode = requireNonNull(mode, "mode");
            return this;
        }

        /**
         * Enables or disables removal of files and directories absent from the source.
         *
         * @param enabled true to mirror the source, false to preserve extra entries
         * @return this builder
         */
        public Builder deleteExtraneous(boolean enabled) {
            deleteExtraneous = enabled;
            return this;
        }

        /**
         * Enables or disables a read-only preview.
         *
         * @param enabled true to calculate changes without applying them
         * @return this builder
         */
        public Builder dryRun(boolean enabled) {
            dryRun = enabled;
            return this;
        }

        /**
         * {@return the selected settings}
         */
        @Override
        public SyncOptions build() {
            return new SyncOptions(mode, deleteExtraneous, dryRun);
        }
    }
}
