package io.github.piscescup.pcommon.io.watch;

import io.github.piscescup.pcommon.contract.StatisticsProvider;
import io.github.piscescup.pcommon.contract.diff.Diffable;
import io.github.piscescup.pcommon.function.failable.FailableConsumer;
import io.github.piscescup.pcommon.io.file.FileCollectors;
import io.github.piscescup.pcommon.io.file.FileInfo;
import io.github.piscescup.pcommon.io.file.FileQuery;
import io.github.piscescup.pcommon.io.file.FileStatistics;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;

import static java.util.Objects.requireNonNull;

/**
 * Immutable state of a directory query. Keys are relative to the query root,
 * values retain the original visited paths. Comparison performs no I/O.
 * Capture visits entries over time, so concurrent changes may be visible.
 *
 * <pre>{@code
 * var query = FileQuery.from(directory).recursive().filesOnly().extension("yaml");
 * var before = query.snapshot();
 * Files.writeString(directory.resolve("app.yaml"), "port: 8080");
 * var changes = before.diff(query.snapshot());
 * changes.created().contains(Path.of("app.yaml")); // true
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class DirectorySnapshot implements Diffable<DirectorySnapshot, FileChangeSet>,
    StatisticsProvider<FileStatistics, RuntimeException> {
    private final Path root;
    private final Instant capturedAt;
    private final SnapshotMode mode;
    private final Map<Path, FileInfo> entries;
    private final Map<Path, String> digests;

    private DirectorySnapshot(FileQuery query, SnapshotMode mode, FailableConsumer<Path, IOException> entering)
        throws IOException {
        root = requireNonNull(query, "query").root();
        this.mode = requireNonNull(mode, "mode");
        var files = new LinkedHashMap<Path, FileInfo>();
        var hashes = new LinkedHashMap<Path, String>();
        query.visit(entering, info -> {
            Path key = root.relativize(info.path());
            files.put(key, info);
            if (mode == SnapshotMode.SHA_256) {
                FileSnapshot.capture(info, mode).sha256().ifPresent(hash -> hashes.put(key, hash));
            }
        });
        capturedAt = Instant.now();
        entries = Collections.unmodifiableMap(files);
        digests = Collections.unmodifiableMap(hashes);
    }

    /**
     * Evaluates a query with a selected comparison policy.
     *
     * @param query the search definition
     * @param mode  the policy for detecting changes
     * @return an immutable observation of the matching entries
     * @throws IOException if reading the tree fails
     */
    public static DirectorySnapshot capture(FileQuery query, SnapshotMode mode) throws IOException {
        return capture(query, mode, _ -> {
        });
    }

    static DirectorySnapshot capture(FileQuery query, SnapshotMode mode, FailableConsumer<Path, IOException> entering)
        throws IOException {
        return new DirectorySnapshot(query, mode, entering);
    }

    /**
     * {@return the query root}
     */
    public Path root() {
        return root;
    }

    /**
     * {@return the time at which capture completed}
     */
    public Instant capturedAt() {
        return capturedAt;
    }

    /**
     * {@return the comparison policy used during capture}
     */
    public SnapshotMode mode() {
        return mode;
    }

    /**
     * {@return read-only metadata keyed by relative path in query order}
     */
    public Map<Path, FileInfo> entries() {
        return entries;
    }

    /**
     * Summarizes the captured entries without reopening the directory or files.
     *
     * @return statistics as of the original traversal
     * @throws ArithmeticException if the byte total overflows
     */
    @Override
    public FileStatistics statistics() {
        return entries.values().stream().collect(FileCollectors.summarizingFiles());
    }

    /**
     * Looks up an entry, including its digest if recorded.
     *
     * @param relative a path relative to this root
     * @return the captured state, empty for a missing key
     */
    public Optional<FileSnapshot> file(Path relative) {
        var info = entries.get(requireNonNull(relative, "relative"));
        return info == null ? Optional.empty() : Optional.of(state(relative, info));
    }

    private FileSnapshot state(Path key, FileInfo info) {
        return new FileSnapshot(info, Optional.ofNullable(digests.get(key)));
    }

    /**
     * Describes how to move from these matching keys to the later selection.
     * Differences caused by changing filters count as changes in membership.
     *
     * @param after the other snapshot of the same root
     * @return added, changed and removed relative paths
     * @throws IllegalArgumentException if roots or comparison policies differ
     */
    @Override
    public FileChangeSet diff(DirectorySnapshot after) {
        requireNonNull(after, "after");
        if (!root.toAbsolutePath().normalize().equals(after.root.toAbsolutePath().normalize()) || mode != after.mode) {
            throw new IllegalArgumentException("Snapshots require the same root and comparison mode");
        }
        var created = new LinkedHashSet<Path>();
        var modified = new LinkedHashSet<Path>();
        var deleted = new LinkedHashSet<Path>();
        for (Path key : entries.keySet()) {
            if (!after.entries.containsKey(key)) deleted.add(key);
        }
        after.entries.forEach((key, info) -> {
            var old = entries.get(key);
            if (old == null) {
                created.add(key);
            } else if (!state(key, old).sameState(after.state(key, info))) {
                modified.add(key);
            }
        });
        return new FileChangeSet(created, modified, deleted);
    }
}
