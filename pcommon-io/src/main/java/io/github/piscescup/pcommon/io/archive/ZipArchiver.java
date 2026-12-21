package io.github.piscescup.pcommon.io.archive;

import io.github.piscescup.pcommon.io.PathUtils;
import io.github.piscescup.pcommon.io.exception.SizeLimitExceededException;
import io.github.piscescup.pcommon.io.file.AtomicFileWriter;
import io.github.piscescup.pcommon.io.file.FileInfo;
import io.github.piscescup.pcommon.io.file.FileQuery;
import io.github.piscescup.pcommon.io.size.DataSize;
import io.github.piscescup.pcommon.io.transfer.ProgressListener;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.nio.channels.Channels;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipOutputStream;

import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static java.util.Objects.requireNonNull;

/**
 * Writes a ZIP archive from a {@link FileQuery} or an explicit list of
 * paths. Names are relative to the input root and sorted by string order.
 * A fixed local timestamp replaces filesystem times for reproducible output
 * with the same content, compression level and JDK implementation.
 *
 * <pre>{@code
 * var archiver = ZipArchiver.builder().compressionLevel(6)
 *     .maxTotalSize(DataSize.ofMebibytes(128)).build();
 * var files = FileQuery.from(source).recursive().excludeDirectory("build");
 * ZipResult result = archiver.archive(files, zip);
 * }</pre>
 *
 * <p>Only plain directories and regular files are accepted. Directory
 * entries contain no data. Select their children explicitly or use a
 * recursive query. Keep input files and directory paths stable during a
 * call. A listener or cancellation failure aborts the pending replacement.
 *
 * @implNote {@link AtomicFileWriter} stages the complete central directory
 * and payload in the destination directory before moving the file into place.
 * Size limits are checked against both planned and actual uncompressed bytes.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class ZipArchiver {
    private static final LocalDateTime TIMESTAMP = LocalDateTime.of(1980, 1, 2, 0, 0);
    private final int level;
    private final DataSize maximum;
    private final ProgressListener listener;
    private final BooleanSupplier cancelled;

    private ZipArchiver(Builder builder) {
        level = builder.level;
        maximum = builder.maximum;
        listener = builder.listener;
        cancelled = builder.cancelled;
    }

    /**
     * Starts with default compression and a one GiB uncompressed size limit.
     *
     * @return a new builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Archives the selected entries. A pre-existing output path encountered
     * by the query is omitted so repeated runs do not include the archive.
     *
     * @param query  the entries to include, relative to the query root
     * @param target the output archive
     * @return the entries written and total input size
     * @throws SizeLimitExceededException if the uncompressed limit is exceeded
     * @throws java.io.InterruptedIOException if cancelled
     * @throws IOException if a path is unsafe, reading fails or the atomic write fails
     */
    public ZipResult archive(FileQuery query, Path target) throws IOException {
        var plan = new Plan(query.root(), target);
        query.forEach(info -> {
            Path path = info.path().toAbsolutePath().normalize();
            if (!path.equals(plan.target)) plan.add(path);
        });
        return plan.write();
    }

    /**
     * Archives explicit paths. Relative paths are resolved against the root.
     * Absolute paths must be normalized descendants of the same root.
     *
     * @param root   the base directory for entry names
     * @param paths  the exact files and directories to include
     * @param target the output archive, distinct from all inputs
     * @return the entries written and total input size
     * @throws SizeLimitExceededException if the uncompressed limit is exceeded
     * @throws java.io.InterruptedIOException if cancelled
     * @throws IOException if a path is invalid, duplicated or cannot be archived
     */
    public ZipResult archive(Path root, Iterable<? extends Path> paths, Path target) throws IOException {
        var plan = new Plan(root, target);
        for (Path path : paths) {
            if (path.getFileSystem() != root.getFileSystem()) throw new ZipException("Different input file system");
            plan.add(plan.root.resolve(path));
        }
        return plan.write();
    }

    /**
     * Holds the sorted inventory and progress counters for a single call.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    private final class Plan {
        private final Path root;
        private final Path target;
        private final Path stagingParent;
        private String stagingEntry;
        private final Set<Path> inputs = new HashSet<>();
        private final Map<String, FileInfo> entries = new TreeMap<>();
        private final ZipTransfer transfer = new ZipTransfer(maximum, cancelled, listener);

        Plan(Path source, Path destination) throws IOException {
            transfer.check();
            root = source.toAbsolutePath().normalize();
            target = destination.toAbsolutePath().normalize();
            ZipPaths.checkDirectory(root);
            if (Files.notExists(root, NOFOLLOW_LINKS)) throw new NoSuchFileException(root.toString());
            if (target.getParent() == null) throw new ZipException("Expected a ZIP filename");
            ZipPaths.checkDirectory(target.getParent());
            stagingParent = ZipPaths.existingParent(target);
            if (!Files.notExists(target, NOFOLLOW_LINKS) && !FileInfo.read(target).regularFile()) {
                throw new ZipException("Expected a regular ZIP destination");
            }
        }

        void add(Path path) throws IOException {
            transfer.check();
            if (!path.equals(path.normalize()) || !PathUtils.isSubPath(root, path) || path.equals(target)) {
                throw new ZipException("Invalid ZIP input path");
            }
            ZipPaths.checkDirectory(path.getParent());
            var info = FileInfo.read(path);
            if (!info.directory() && !info.regularFile()) throw new ZipException("Unsupported ZIP input type");
            String name = root.relativize(path).toString().replace(root.getFileSystem().getSeparator(), "/");
            if (info.directory()) name += "/";
            if (!inputs.add(path) || !ZipPaths.resolve(root, name).equals(path)
                || entries.putIfAbsent(name, info) != null) {
                throw new ZipException("Duplicate or ambiguous ZIP entry");
            }
            if (path.equals(stagingParent)) stagingEntry = name;
            if (info.regularFile()) transfer.plan(info.size().toBytes());
        }

        private void checkUnchanged(FileInfo expected) throws IOException {
            ZipPaths.checkDirectory(expected.path().getParent());
            if (!expected.equals(FileInfo.read(expected.path()))) throw new ZipException("ZIP input changed");
        }

        private Object directoryIdentity() throws IOException {
            var attrs = Files.readAttributes(stagingParent, BasicFileAttributes.class, NOFOLLOW_LINKS);
            return attrs.fileKey() != null ? attrs.fileKey() : attrs.creationTime();
        }

        ZipResult write() throws IOException {
            transfer.check();
            // Staging can change the size and mtime of exactly one selected directory.
            // Check the original snapshot, then refresh it before any progress callbacks.
            if (stagingEntry != null) checkUnchanged(entries.get(stagingEntry));
            var identity = stagingEntry == null ? null : directoryIdentity();
            AtomicFileWriter.to(target).write(output -> {
                if (identity != null) {
                    var current = FileInfo.read(stagingParent);
                    if (!current.directory() || !identity.equals(directoryIdentity())) {
                        throw new ZipException("ZIP input directory changed");
                    }
                    entries.put(stagingEntry, current);
                }
                try (var zip = new ZipOutputStream(new BufferedOutputStream(output))) {
                    zip.setLevel(level);
                    for (var entry : entries.entrySet()) {
                        transfer.check();
                        var info = entry.getValue();
                        checkUnchanged(info);
                        var item = new ZipEntry(entry.getKey());
                        item.setTimeLocal(TIMESTAMP);
                        zip.putNextEntry(item);
                        if (info.regularFile()) {
                            try (var input = Channels.newInputStream(FileInfo.openRegularFile(info.path()))) {
                                transfer.copy(input, zip, info.size().toBytes(), Long.MAX_VALUE);
                            }
                        }
                        zip.closeEntry();
                    }
                }
                transfer.check();
                ZipPaths.checkDirectory(target.getParent());
            });
            return new ZipResult(java.util.List.copyOf(entries.keySet()), transfer.size(), false);
        }
    }

    /**
     * Configures independent archive writers. Builders are mutable and
     * each call to {@link #build()} takes a snapshot.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public static final class Builder implements io.github.piscescup.pcommon.contract.Builder<ZipArchiver> {
        private int level = Deflater.DEFAULT_COMPRESSION;
        private DataSize maximum = DataSize.ofGibibytes(1);
        private ProgressListener listener = _ -> { };
        private BooleanSupplier cancelled = () -> false;

        private Builder() {
        }

        /**
         * Selects the DEFLATE compression level.
         *
         * @param level zero to nine, or {@link Deflater#DEFAULT_COMPRESSION}
         * @return this builder
         * @throws IllegalArgumentException if the level is outside this range
         */
        public Builder compressionLevel(int level) {
            if (level < Deflater.DEFAULT_COMPRESSION || level > Deflater.BEST_COMPRESSION) {
                throw new IllegalArgumentException("Invalid ZIP compression level");
            }
            this.level = level;
            return this;
        }

        /**
         * Limits the total number of uncompressed input bytes.
         *
         * @param maximum the inclusive size limit
         * @return this builder
         */
        public Builder maxTotalSize(DataSize maximum) {
            this.maximum = requireNonNull(maximum, "maximum");
            return this;
        }

        /**
         * Observes cumulative input bytes after each copied block.
         *
         * @param listener receives progress on the calling thread
         * @return this builder
         */
        public Builder onProgress(ProgressListener listener) {
            this.listener = requireNonNull(listener, "listener");
            return this;
        }

        /**
         * Checks for cancellation before scanning, during copying and before publication.
         *
         * @param cancelled returns true to abort the operation
         * @return this builder
         */
        public Builder cancelWhen(BooleanSupplier cancelled) {
            this.cancelled = requireNonNull(cancelled, "cancelled");
            return this;
        }

        /**
         * Captures the current settings.
         *
         * @return a reusable ZIP archiver
         */
        @Override
        public ZipArchiver build() {
            return new ZipArchiver(this);
        }
    }
}
