package io.github.piscescup.pcommon.io.file;

import io.github.piscescup.pcommon.contract.Snapshotable;
import io.github.piscescup.pcommon.contract.StatisticsProvider;
import io.github.piscescup.pcommon.function.failable.FailableConsumer;
import io.github.piscescup.pcommon.function.failable.FailablePredicate;
import io.github.piscescup.pcommon.io.FilenameUtils;
import io.github.piscescup.pcommon.io.size.DataSize;
import io.github.piscescup.pcommon.io.watch.DirectorySnapshot;
import io.github.piscescup.pcommon.io.watch.FileWatcher;
import io.github.piscescup.pcommon.io.watch.SnapshotMode;
import io.github.piscescup.pcommon.lang.range.Range;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.*;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collector;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import static java.util.Objects.requireNonNull;

/**
 * Immutable, reusable directory queries. Each evaluation takes a fresh
 * traversal. By default only immediate children are returned, including
 * directories and symbolic links. The root itself is never a result.
 * Directory links are not followed. Windows junctions are reported as special entries.
 *
 * <p>Filters combine with logical AND. An ordinary filter controls which
 * entries are returned. {@link #excludeDirectory(String...)} also prevents
 * traversal of the matching subtree. Unsorted queries visit entries in
 * depth-first order with the provider's ordering inside each directory.
 *
 * <pre>{@code
 * var sources = FileQuery.from(directory)
 *         .recursive()
 *         .excludeDirectory(".git", "target")
 *         .filesOnly()
 *         .extension("java");
 * var large = sources.largerThan(DataSize.ofKibibytes(10))
 *         .sortedBySizeDescending().list();
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class FileQuery implements Snapshotable<DirectorySnapshot, IOException>,
    StatisticsProvider<FileStatistics, IOException> {
    private static final FailableConsumer<Path, IOException> IGNORE_DIRECTORY = FailableConsumer.empty();

    private final Path root;
    private final int depth;
    private final Set<String> excluded;
    private final FailablePredicate<FileInfo, IOException> matches;
    private final Comparator<? super FileInfo> order;

    private FileQuery(Path root, int depth, Set<String> excluded,
                      FailablePredicate<FileInfo, IOException> matches, Comparator<? super FileInfo> order) {
        this.root = root;
        this.depth = depth;
        this.excluded = excluded;
        this.matches = matches;
        this.order = order;
    }

    /**
     * Starts a query for the direct children of a directory. Building a
     * query performs no I/O. Evaluation or starting a watcher opens the root.
     *
     * @param directory the search root
     * @return a query of depth one
     */
    public static FileQuery from(Path directory) {
        return new FileQuery(requireNonNull(directory, "directory"), 1, Set.of(), _ -> true, null);
    }

    /**
     * {@return the search root as supplied to {@link #from(Path)}}
     */
    public Path root() {
        return root;
    }

    /**
     * Captures the matching entries using size, modification time and entry type.
     *
     * @return an immutable snapshot keyed by paths relative to {@link #root()}
     * @throws IOException if traversal fails
     */
    @Override
    public DirectorySnapshot snapshot() throws IOException {
        return snapshot(SnapshotMode.METADATA);
    }

    /**
     * Captures matching entries using the specified comparison policy.
     *
     * @param mode the policy for detecting modifications
     * @return an immutable snapshot of the matching entries
     * @throws IOException if traversal or reading file contents fails
     */
    public DirectorySnapshot snapshot(SnapshotMode mode) throws IOException {
        return DirectorySnapshot.capture(this, mode);
    }

    /**
     * Configures monitoring of this query. Depth, exclusions and filters are
     * retained. Starting the watcher establishes the initial baseline.
     *
     * @return a builder for a new watcher
     */
    public FileWatcher.Builder watch() {
        return FileWatcher.builder(this);
    }

    /**
     * {@return a query that descends into every non-excluded directory}
     */
    public FileQuery recursive() {
        return maxDepth(Integer.MAX_VALUE);
    }

    /**
     * Sets a depth limit, replacing any previous limit. Zero returns no
     * entries, one includes immediate children and two includes grandchildren.
     *
     * @param depth the maximum distance from the root
     * @return a query with the given depth limit
     * @throws IllegalArgumentException if the depth is negative
     */
    public FileQuery maxDepth(int depth) {
        if (depth < 0) throw new IllegalArgumentException("Depth must be nonnegative");
        return new FileQuery(root, depth, excluded, matches, order);
    }

    /**
     * Skips directories with any of the given exact, case-sensitive names
     * at every level below the root. Repeated calls add to the exclusions.
     * A regular file with the same name is unaffected.
     *
     * @param names individual directory names
     * @return a query that omits these directories and their contents
     * @throws IllegalArgumentException for an empty name or a path separator
     */
    public FileQuery excludeDirectory(String... names) {
        var skipped = new HashSet<>(excluded);
        for (String name : requireNonNull(names, "names")) {
            requireNonNull(name, "name");
            if (name.isEmpty() || name.indexOf('/') >= 0 || name.indexOf('\\') >= 0) {
                throw new IllegalArgumentException("Expected a directory name");
            }
            skipped.add(name);
        }
        return new FileQuery(root, depth, Set.copyOf(skipped), matches, order);
    }

    /**
     * {@return a query restricted to regular files, excluding links and special files}
     */
    public FileQuery filesOnly() {
        return filter(FileInfo::regularFile);
    }

    /**
     * {@return a query restricted to directories, excluding symbolic links}
     */
    public FileQuery directoriesOnly() {
        return filter(FileInfo::directory);
    }

    /**
     * Adds a condition on the metadata already read by the traversal.
     *
     * @param predicate the condition for accepting an entry
     * @return a query with this additional filter
     */
    public FileQuery filter(Predicate<? super FileInfo> predicate) {
        requireNonNull(predicate, "predicate");
        return filterIO(predicate::test);
    }

    /**
     * Adds a checked predicate evaluated only after earlier filters succeed.
     * A failure terminates traversal. Stream consumers receive an
     * {@link UncheckedIOException}, other terminal operations expose its cause.
     *
     * @param predicate the condition, which may perform I/O
     * @return a query with the additional condition
     */
    public FileQuery filterIO(FailablePredicate<? super FileInfo, ? extends IOException> predicate) {
        requireNonNull(predicate, "predicate");
        return new FileQuery(root, depth, excluded,
            info -> matches.testOrThrow(info) && predicate.testOrThrow(info), order);
    }

    /**
     * Selects regular files with the given byte signature. Place inexpensive
     * metadata filters first to avoid opening files unnecessarily.
     *
     * @param signature the pattern and offset to inspect
     * @return a query restricted to matching regular files
     */
    public FileQuery matchesSignature(FileSignature signature) {
        return filterIO(requireNonNull(signature, "signature")::matches);
    }

    /**
     * Selects files beginning with a hexadecimal signature.
     *
     * @param hex a nonempty sequence of hexadecimal byte pairs
     * @return a query restricted to matching regular files
     * @throws IllegalArgumentException for empty or malformed hexadecimal input
     */
    public FileQuery magicNumber(String hex) {
        return matchesSignature(FileSignature.ofHex(hex));
    }

    /**
     * Tests the last path component without the parent path.
     *
     * @param predicate the filename condition
     * @return a query restricted to matching names
     */
    public FileQuery filterName(Predicate<? super String> predicate) {
        requireNonNull(predicate, "predicate");
        return filter(info -> predicate.test(info.name()));
    }

    /**
     * Matches the final extension using {@link FilenameUtils#hasExtension}.
     *
     * @param extension the case-sensitive extension, optionally prefixed by a dot
     * @return a query restricted to matching extensions
     */
    public FileQuery extension(String extension) {
        requireNonNull(extension, "extension");
        return filterName(name -> FilenameUtils.hasExtension(name, extension));
    }

    /**
     * Selects entries strictly larger than a size.
     *
     * @param minimum the exclusive lower bound
     * @return a query with the size condition
     */
    public FileQuery largerThan(DataSize minimum) {
        return sizeBetween(Range.greaterThan(minimum));
    }

    /**
     * Selects entries strictly smaller than a size.
     *
     * @param maximum the exclusive upper bound
     * @return a query with the size condition
     */
    public FileQuery smallerThan(DataSize maximum) {
        return sizeBetween(Range.lessThan(maximum));
    }

    /**
     * Selects entries within the given size range, respecting open and closed bounds.
     *
     * @param sizes the accepted sizes
     * @return a query with the size condition
     */
    public FileQuery sizeBetween(Range<DataSize> sizes) {
        requireNonNull(sizes, "sizes");
        return filter(info -> sizes.contains(info.size()));
    }

    /**
     * Selects entries by their last modification time.
     *
     * @param times the accepted instants
     * @return a query with the time condition
     */
    public FileQuery modifiedBetween(Range<Instant> times) {
        requireNonNull(times, "times");
        return filter(info -> times.contains(info.lastModifiedTime()));
    }

    /**
     * Selects entries modified in a window ending at the time of this call.
     *
     * @param duration the nonnegative length of the window
     * @return a query with both endpoints included
     * @throws IllegalArgumentException if the duration is negative
     */
    public FileQuery modifiedWithin(Duration duration) {
        return modifiedWithin(duration, Clock.systemUTC());
    }

    /**
     * Captures the clock once and includes both ends of the interval
     * {@code [now - duration, now]}. Future timestamps are excluded.
     *
     * @param duration the nonnegative length of the window
     * @param clock    the clock supplying the upper endpoint
     * @return a query with a fixed window, even on later evaluations
     * @throws IllegalArgumentException if the duration is negative
     */
    public FileQuery modifiedWithin(Duration duration, Clock clock) {
        if (requireNonNull(duration, "duration").isNegative()) {
            throw new IllegalArgumentException("Duration must be nonnegative");
        }
        Instant now = requireNonNull(clock, "clock").instant();
        return modifiedBetween(Range.closed(now.minus(duration), now));
    }

    /**
     * Sorts results by size, largest first, breaking ties by path.
     *
     * @return a query ordered by descending size
     */
    public FileQuery sortedBySizeDescending() {
        return sorted(Comparator.comparing(FileInfo::size).reversed().thenComparing(FileInfo::path));
    }

    /**
     * Replaces the result ordering. Sorting buffers all matching entries.
     *
     * @param comparator the requested order
     * @return a query ordered by the comparator
     */
    public FileQuery sorted(Comparator<? super FileInfo> comparator) {
        return new FileQuery(root, depth, excluded, matches, requireNonNull(comparator, "comparator"));
    }

    /**
     * Opens a sequential stream. Close it with try-with-resources, especially
     * when short-circuiting. An unsorted traversal keeps at most one open
     * directory per level. Changes during traversal may be visible. If a
     * pending subdirectory has become a link or a file when traversal
     * resumes, the traversal fails instead of descending into it.
     *
     * @return a new stream of matching entries
     * @throws IOException          if the root cannot be opened as a directory
     * @throws UncheckedIOException during traversal if another I/O operation fails
     */
    public Stream<FileInfo> stream() throws IOException {
        return stream(IGNORE_DIRECTORY);
    }

    private Stream<FileInfo> stream(FailableConsumer<? super Path, ? extends IOException> entering)
        throws IOException {
        enter(root, entering);
        if (depth == 0) return Stream.empty();
        var traversal = new Traversal(entering);
        Stream<FileInfo> stream = StreamSupport.stream(traversal, false).onClose(traversal::close);
        return order == null ? stream : stream.sorted(order);
    }

    private static void enter(Path path, FailableConsumer<? super Path, ? extends IOException> entering)
        throws IOException {
        requireDirectory(path);
        if (entering != IGNORE_DIRECTORY) {
            entering.acceptOrThrow(path);
            // A callback can replace the directory before it is opened.
            requireDirectory(path);
        }
    }

    private static void requireDirectory(Path path) throws IOException {
        if (!FileInfo.read(path).directory()) throw new NotDirectoryException(path.toString());
    }

    /**
     * Summarizes matching entries in a fresh traversal. Only matching
     * directories contribute to the directory count.
     *
     * @return the counts, total size and file extrema
     * @throws IOException         if traversal or a checked filter fails
     * @throws ArithmeticException if a count or byte total overflows
     */
    @Override
    public FileStatistics statistics() throws IOException {
        return collect(FileCollectors.summarizingFiles());
    }

    /**
     * Summarizes matching regular files in groups by final extension.
     *
     * @return an unmodifiable map, with the empty key for extensionless files
     * @throws IOException         if traversal or a checked filter fails
     * @throws ArithmeticException if a count or byte total overflows
     */
    public Map<String, FileStatistics> statisticsByExtension() throws IOException {
        return collect(FileCollectors.summarizingByExtension());
    }

    /**
     * Reduces the matching entries and closes the traversal on completion or failure.
     *
     * @param collector the reduction to perform
     * @param <R>       the result type
     * @return the reduction result
     * @throws IOException if traversal or a checked filter fails
     */
    public <R> R collect(Collector<? super FileInfo, ?, R> collector) throws IOException {
        requireNonNull(collector, "collector");
        try (var entries = stream()) {
            return entries.collect(collector);
        } catch (UncheckedIOException e) {
            throw unwrap(e);
        }
    }

    /**
     * Collects the results and closes the traversal.
     *
     * @return an unmodifiable list of matching snapshots
     * @throws IOException if opening, visiting or closing a directory fails
     */
    public List<FileInfo> list() throws IOException {
        try (var entries = stream()) {
            return entries.toList();
        } catch (UncheckedIOException e) {
            throw unwrap(e);
        }
    }

    /**
     * Processes results in order, closing the traversal even if the action
     * fails. The callback may throw a checked I/O exception.
     *
     * @param action the operation to invoke on each matching entry
     * @throws IOException if traversal or the action fails
     */
    public void forEach(FailableConsumer<? super FileInfo, ? extends IOException> action) throws IOException {
        visit(IGNORE_DIRECTORY, action);
    }

    /**
     * Observes directories entered during traversal as well as matching entries.
     * The directory callback runs for the root and before opening each included
     * subtree, independent of result filters. This lets a watcher register a
     * directory before listing its children. Sorting applies to results only.
     * Callbacks should leave the directory structure unchanged.
     *
     * @param entering the callback for the root and each visited subdirectory
     * @param action   the callback for matching entries
     * @throws IOException if opening, traversing or either callback fails
     */
    public void visit(FailableConsumer<? super Path, ? extends IOException> entering,
                      FailableConsumer<? super FileInfo, ? extends IOException> action) throws IOException {
        requireNonNull(entering, "entering");
        requireNonNull(action, "action");
        try (var entries = stream(entering)) {
            var iterator = entries.iterator();
            while (iterator.hasNext()) action.acceptOrThrow(iterator.next());
        } catch (UncheckedIOException e) {
            throw unwrap(e);
        }
    }

    private static IOException unwrap(UncheckedIOException failure) {
        var cause = failure.getCause();
        for (var cleanup : failure.getSuppressed()) {
            if (cleanup != cause) cause.addSuppressed(cleanup);
        }
        return cause;
    }

    private record Level(DirectoryStream<Path> entries, Iterator<Path> iterator) {
        static Level open(Path directory) throws IOException {
            var entries = Files.newDirectoryStream(directory);
            try {
                return new Level(entries, entries.iterator());
            } catch (RuntimeException | Error failure) {
                try (entries) {
                    throw failure;
                }
            }
        }
    }

    private final class Traversal extends Spliterators.AbstractSpliterator<FileInfo> implements AutoCloseable {
        private final Deque<Level> levels = new ArrayDeque<>();
        private final FailableConsumer<? super Path, ? extends IOException> entering;
        private Path pending;

        Traversal(FailableConsumer<? super Path, ? extends IOException> entering) throws IOException {
            super(Long.MAX_VALUE, ORDERED | NONNULL);
            this.entering = entering;
            levels.push(Level.open(root));
        }

        @Override
        public Spliterator<FileInfo> trySplit() {
            return null;
        }

        @Override
        public boolean tryAdvance(Consumer<? super FileInfo> action) {
            requireNonNull(action, "action");
            try {
                FileInfo entry = nextMatch();
                if (entry == null) return false;
                action.accept(entry);
                return true;
            } catch (IOException e) {
                try (this) {
                    throw new UncheckedIOException(e);
                }
            } catch (RuntimeException | Error failure) {
                try (this) {
                    throw failure;
                }
            }
        }

        private FileInfo nextMatch() throws IOException {
            while (!levels.isEmpty()) {
                // A callback may have replaced the entry since we returned its metadata.
                if (pending != null) {
                    enter(pending, entering);
                    levels.push(Level.open(pending));
                    pending = null;
                }
                var level = levels.peek();
                Path path;
                try {
                    if (!level.iterator.hasNext()) {
                        levels.pop().entries.close();
                        continue;
                    }
                    path = level.iterator.next();
                } catch (DirectoryIteratorException e) {
                    throw e.getCause();
                }
                var info = FileInfo.read(path);
                if (info.directory()) {
                    if (excluded.contains(path.getFileName().toString())) continue;
                    if (levels.size() < depth) pending = path;
                }
                if (matches.testOrThrow(info)) return info;
            }
            return null;
        }

        @Override
        public void close() {
            pending = null;
            IOException failure = null;
            while (!levels.isEmpty()) {
                try {
                    levels.pop().entries.close();
                } catch (IOException e) {
                    if (failure == null) failure = e;
                    else if (failure != e) failure.addSuppressed(e);
                }
            }
            if (failure != null) throw new UncheckedIOException(failure);
        }
    }
}
