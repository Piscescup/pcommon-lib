package io.github.piscescup.pcommon.io.archive;

import io.github.piscescup.pcommon.io.exception.SizeLimitExceededException;
import io.github.piscescup.pcommon.io.file.FileInfo;
import io.github.piscescup.pcommon.io.file.TempDirectory;
import io.github.piscescup.pcommon.io.size.DataSize;
import io.github.piscescup.pcommon.io.transfer.ProgressListener;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.channels.Channels;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.*;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.zip.ZipException;
import java.util.zip.ZipInputStream;

import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static java.nio.file.StandardOpenOption.CREATE_NEW;
import static java.util.Objects.requireNonNull;

/**
 * Validates and extracts bounded, single-disk ZIP archives with UTF-8 names
 * and stored or deflated entries. A preview reads the same payload and
 * checks the same limits without creating files.
 *
 * <pre>{@code
 * var options = ZipExtractor.builder().maxEntries(200)
 *     .maxEntrySize(DataSize.ofMebibytes(8))
 *     .maxTotalSize(DataSize.ofMebibytes(64))
 *     .maxCompressionRatio(100);
 * ZipResult preview = options.dryRun(true).build().extract(zip, target);
 * ZipResult written = options.dryRun(false).build().extract(zip, target);
 * }</pre>
 *
 * <p>Absolute names, dot components, backslashes, Windows device names,
 * alternate data streams, symbolic links and special entries are rejected.
 * Names are limited to 4,096 UTF-8 bytes and 128 components. Existing
 * directories can be reused. Existing files are never replaced.
 *
 * <p>Keep the archive and destination tree stable throughout extraction.
 * All entries are verified in a private staging tree before publication.
 * An existing destination hosts its own staging directory.
 * A new tree is normally moved as a unit. ZIP filesystems and existing
 * trees receive files individually, so a filesystem failure during
 * publication may leave a subset of the verified files in place.
 *
 * @implNote Central-directory sizes constrain each read. After decompression,
 * local names, methods, CRCs and actual sizes must agree with the directory.
 * Skipped duplicates still count towards every extraction limit.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class ZipExtractor {
    /**
     * Selects among repeated names within the archive. File/directory
     * conflicts and collisions with existing files always fail.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public enum DuplicatePolicy {
        /**
         * Reject any repeated output path.
         */
        REJECT,
        /**
         * Keep the first occurrence in local entry order.
         */
        KEEP_FIRST,
        /**
         * Keep the last occurrence in local entry order.
         */
        KEEP_LAST
    }

    private final long maxEntrySize;
    private final DataSize maxTotalSize;
    private final int maxEntries;
    private final BigDecimal maxRatio;
    private final DuplicatePolicy duplicates;
    private final boolean dryRun;
    private final ProgressListener listener;
    private final BooleanSupplier cancelled;

    private ZipExtractor(Builder builder) {
        maxEntrySize = builder.maxEntrySize.toBytes();
        maxTotalSize = builder.maxTotalSize;
        maxEntries = builder.maxEntries;
        maxRatio = BigDecimal.valueOf(builder.maxRatio);
        duplicates = builder.duplicates;
        dryRun = builder.dryRun;
        listener = builder.listener;
        cancelled = builder.cancelled;
    }

    /**
     * Starts with a 256 MiB per-entry limit, a one GiB total limit,
     * 10,000 entries, a ratio of 200 and duplicate rejection.
     *
     * @return a new builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Validates the archive and, unless in preview mode, publishes the
     * selected entries under a separate destination directory.
     *
     * @param archive     the regular ZIP file
     * @param destination the directory to create or extend
     * @return selected names and the total number of bytes validated
     * @throws SizeLimitExceededException if a byte, ratio or entry count limit is exceeded
     * @throws java.io.InterruptedIOException if cancelled before publication
     * @throws IOException if the archive or a path is unsafe, corrupt or inaccessible
     */
    public ZipResult extract(Path archive, Path destination) throws IOException {
        var transfer = new ZipTransfer(maxTotalSize, cancelled, listener);
        transfer.check();
        Path root = destination.toAbsolutePath().normalize();
        if (root.getParent() == null) throw new ZipException("Cannot extract into a filesystem root");
        ZipPaths.checkDirectory(root);
        try (var channel = FileInfo.openRegularFile(archive)) {
            var inventory = ZipDirectory.read(channel, maxEntries, transfer);
            var selected = select(root, inventory, transfer);
            if (dryRun) {
                return unpack(channel, inventory, selected, transfer, root, null);
            }
            Path parent = Files.notExists(root, NOFOLLOW_LINKS) ? ZipPaths.existingParent(root) : root;
            ZipPaths.checkDirectory(parent);
            try (var staging = TempDirectory.create(parent, ".pcommon-zip-")) {
                if (selected.keySet().stream().anyMatch(path -> path.startsWith(staging.path()))) {
                    throw new ZipException("ZIP output conflicts with the staging directory");
                }
                var result = unpack(channel, inventory, selected, transfer, root, staging.path());
                publish(root, staging.path(), selected);
                return result;
            }
        }
    }

    private Map<Path, ZipDirectory.Entry> select(Path root, List<ZipDirectory.Entry> inventory,
                                                  ZipTransfer transfer) throws IOException {
        var selected = new LinkedHashMap<Path, ZipDirectory.Entry>();
        for (var entry : inventory) {
            transfer.check();
            Path path = ZipPaths.resolve(root, entry.name());
            ZipPaths.checkTarget(path, entry.directory());
            long limit = limit(entry);
            if (entry.size() > limit) throw new SizeLimitExceededException(DataSize.ofBytes(limit));
            transfer.plan(entry.size());
            var previous = selected.putIfAbsent(path, entry);
            if (previous != null) {
                if (duplicates == DuplicatePolicy.REJECT || previous.directory() != entry.directory()) {
                    throw new ZipException("Duplicate ZIP path");
                }
                if (duplicates == DuplicatePolicy.KEEP_LAST) {
                    // putLast alone retains the old key's spelling on case-insensitive paths.
                    selected.remove(path);
                    selected.put(path, entry);
                }
            }
        }
        // Walk one ancestor chain at a time. Retaining every prefix of
        // every deep name would multiply the space needed by the inventory.
        for (Path path : selected.keySet()) {
            for (Path parent = path.getParent(); !parent.equals(root); parent = parent.getParent()) {
                var ancestor = selected.get(parent);
                if (ancestor != null && !ancestor.directory()) {
                    throw new ZipException("ZIP file conflicts with a directory");
                }
            }
        }
        return selected;
    }

    private long limit(ZipDirectory.Entry entry) {
        var ratioBytes = maxRatio.multiply(BigDecimal.valueOf(entry.compressed()));
        return ratioBytes.min(BigDecimal.valueOf(maxEntrySize)).longValue();
    }

    private ZipResult unpack(SeekableByteChannel channel, List<ZipDirectory.Entry> inventory,
                             Map<Path, ZipDirectory.Entry> selected, ZipTransfer transfer,
                             Path root, Path staging) throws IOException {
        var names = new ArrayList<String>();
        try (var input = new ZipInputStream(new BufferedInputStream(Channels.newInputStream(channel.position(0))))) {
            for (var entry : inventory) {
                transfer.check();
                var local = input.getNextEntry();
                entry.checkHeader(local);
                Path path = ZipPaths.resolve(root, entry.name());
                boolean keep = selected.get(path) == entry;
                if (keep) names.add(entry.name());
                Path output = keep && staging != null ? staging.resolve(root.relativize(path)) : null;
                try (var sink = openTarget(output, entry.directory())) {
                    transfer.copy(input, sink, entry.size(), limit(entry));
                }
                entry.checkPayload(local);
            }
            if (input.getNextEntry() != null) throw new ZipException("Unlisted local ZIP entry");
        }
        transfer.check();
        return new ZipResult(names, transfer.size(), dryRun);
    }

    private static OutputStream openTarget(Path path, boolean directory) throws IOException {
        if (path == null) return OutputStream.nullOutputStream();
        ZipPaths.checkTarget(path, directory);
        Files.createDirectories(directory ? path : path.getParent());
        return directory ? OutputStream.nullOutputStream() : Files.newOutputStream(path, CREATE_NEW);
    }

    private static void publish(Path root, Path staging, Map<Path, ZipDirectory.Entry> selected) throws IOException {
        ZipPaths.checkDirectory(root);
        ZipPaths.checkDirectory(staging);
        if (Files.notExists(root, NOFOLLOW_LINKS)) {
            createMissingDirectories(root.getParent());
            if (!root.getFileSystem().provider().getScheme().equalsIgnoreCase("jar")) {
                Files.move(staging, root);
                return;
            }
            // ZipFS moves only the directory entry, leaving its children in staging.
            Files.createDirectory(root);
        }
        for (var item : selected.entrySet()) {
            ZipPaths.checkTarget(item.getKey(), item.getValue().directory());
        }
        for (var item : selected.entrySet()) {
            Path target = item.getKey();
            if (item.getValue().directory()) {
                createMissingDirectories(target);
            } else {
                createMissingDirectories(target.getParent());
                ZipPaths.checkTarget(target, false);
                Files.move(staging.resolve(root.relativize(target)), target);
            }
        }
    }

    private static void createMissingDirectories(Path directory) throws IOException {
        // A provider can deny even an attempted mkdir in a read-only parent.
        if (!Files.isDirectory(directory, NOFOLLOW_LINKS)) Files.createDirectories(directory);
    }

    /**
     * Collects extraction limits and callbacks. Reusing a builder leaves
     * previously built extractors unchanged.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public static final class Builder implements io.github.piscescup.pcommon.contract.Builder<ZipExtractor> {
        private DataSize maxEntrySize = DataSize.ofMebibytes(256);
        private DataSize maxTotalSize = DataSize.ofGibibytes(1);
        private int maxEntries = 10000;
        private double maxRatio = 200;
        private DuplicatePolicy duplicates = DuplicatePolicy.REJECT;
        private boolean dryRun;
        private ProgressListener listener = _ -> { };
        private BooleanSupplier cancelled = () -> false;

        private Builder() {
        }

        /**
         * Limits the uncompressed byte count of any one entry.
         *
         * @param maximum the inclusive per-entry bound
         * @return this builder
         */
        public Builder maxEntrySize(DataSize maximum) {
            maxEntrySize = requireNonNull(maximum, "maximum");
            return this;
        }

        /**
         * Limits the sum of uncompressed sizes across the archive.
         *
         * @param maximum the inclusive total bound
         * @return this builder
         */
        public Builder maxTotalSize(DataSize maximum) {
            maxTotalSize = requireNonNull(maximum, "maximum");
            return this;
        }

        /**
         * Limits all files, directories and duplicate entries combined.
         *
         * @param maximum the inclusive entry count bound
         * @return this builder
         * @throws IllegalArgumentException if the limit is not positive
         */
        public Builder maxEntries(int maximum) {
            if (maximum <= 0) throw new IllegalArgumentException("Expected a positive entry limit");
            maxEntries = maximum;
            return this;
        }

        /**
         * Limits uncompressed bytes divided by compressed bytes per entry.
         * A violation reports the corresponding byte bound.
         *
         * @param maximum the positive, finite, inclusive ratio
         * @return this builder
         * @throws IllegalArgumentException for a non-positive or non-finite ratio
         */
        public Builder maxCompressionRatio(double maximum) {
            if (!Double.isFinite(maximum) || maximum <= 0) throw new IllegalArgumentException("Invalid ZIP ratio");
            maxRatio = maximum;
            return this;
        }

        /**
         * Specifies how to handle repeated paths inside the archive.
         *
         * @param policy the duplicate selection rule
         * @return this builder
         */
        public Builder duplicatePolicy(DuplicatePolicy policy) {
            duplicates = requireNonNull(policy, "policy");
            return this;
        }

        /**
         * Enables or disables validation without writing to disk.
         *
         * @param enabled true for a read-only preview
         * @return this builder
         */
        public Builder dryRun(boolean enabled) {
            dryRun = enabled;
            return this;
        }

        /**
         * Reports cumulative uncompressed bytes, including dry runs.
         *
         * @param listener receives progress on the calling thread
         * @return this builder
         */
        public Builder onProgress(ProgressListener listener) {
            this.listener = requireNonNull(listener, "listener");
            return this;
        }

        /**
         * Requests cancellation during validation and up to publication.
         *
         * @param cancelled returns true to stop before publishing any files
         * @return this builder
         */
        public Builder cancelWhen(BooleanSupplier cancelled) {
            this.cancelled = requireNonNull(cancelled, "cancelled");
            return this;
        }

        /**
         * Captures the current limits and callbacks.
         *
         * @return a reusable ZIP extractor
         */
        @Override
        public ZipExtractor build() {
            return new ZipExtractor(this);
        }
    }
}
