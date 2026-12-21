package io.github.piscescup.pcommon.io.watch;

import io.github.piscescup.pcommon.function.failable.FailableConsumer;
import io.github.piscescup.pcommon.io.file.FileQuery;

import java.io.Closeable;
import java.io.IOException;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

import static java.nio.file.StandardWatchEventKinds.*;
import static java.util.Objects.requireNonNull;

/**
 * Monitors a {@link FileQuery} on a single virtual thread. Registers each
 * directory before enumerating its children, respecting depth and exclusions.
 * After a quiet period, any native signal, including overflow or an invalid
 * key, triggers a fresh snapshot. Callbacks report net changes only. Files
 * created and removed between observations can be missed. Changes to a
 * predicate alone do not trigger a scan.
 *
 * <p>Starting establishes the baseline synchronously. Existing files do not
 * produce creation events. Individual callbacks run in creation, modification
 * and deletion groups followed by batch callbacks. A scan or listener failure
 * terminates monitoring and is available via {@link #failure()} or {@link #await()}.
 * Always close the watcher when done.
 *
 * <pre>{@code
 * var query = FileQuery.from(directory).recursive().excludeDirectory("target")
 *         .filesOnly().extension("yaml");
 * try (var watcher = query.watch().debounce(Duration.ofMillis(200))
 *         .onChanges(changes -> System.out.println(changes.modified())).start()) {
 *     boolean running = watcher.isRunning();
 * }
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class FileWatcher implements Closeable {
    private final FileQuery query;
    private final SnapshotMode mode;
    private final long debounce;
    private final List<FileChangeListener> listeners;
    private final List<FailableConsumer<? super FileChangeSet, ? extends IOException>> batches;
    private final WatchService service;
    private final Thread worker;
    private final Object shutdown = new Object();
    private boolean waiting;
    private boolean closeStarted;
    private Set<WatchKey> active = Set.of();
    private DirectorySnapshot previous;
    private volatile boolean stopping;
    private volatile Throwable failure;

    private FileWatcher(Builder builder) throws IOException {
        query = builder.query();
        mode = builder.mode;
        debounce = builder.debounce;
        listeners = List.copyOf(builder.listeners);
        batches = List.copyOf(builder.batches);
        worker = Thread.ofVirtual().name("pcommon-file-watcher").unstarted(this::run);
        service = query.root().getFileSystem().newWatchService();
    }

    /**
     * {@return a builder awaiting a directory, with a 100 ms quiet period and metadata comparison}
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Reuses all settings of a query, including traversal exclusions.
     *
     * @param query the query to evaluate on each change
     * @return a builder with the given query
     */
    public static Builder builder(FileQuery query) {
        var builder = new Builder();
        builder.query = requireNonNull(query, "query");
        return builder;
    }

    private void start() throws IOException {
        try {
            previous = scan();
            worker.start();
        } catch (IOException | RuntimeException | Error failure) {
            try (service) {
                throw failure;
            }
        }
    }

    private DirectorySnapshot scan() throws IOException {
        var next = new HashSet<WatchKey>();
        for (int attempt = 0; ; attempt++) {
            try {
                var snapshot = DirectorySnapshot.capture(query, mode, path ->
                    next.add(path.register(service, ENTRY_CREATE, ENTRY_DELETE, ENTRY_MODIFY)));
                for (var stale : active) {
                    if (!next.contains(stale)) stale.cancel();
                }
                active = next;
                return snapshot;
            } catch (NoSuchFileException | NotDirectoryException changed) {
                // A move can invalidate an entry between listing it and opening it.
                if (attempt == 2) throw changed;
                for (var key : next) {
                    if (!active.contains(key)) key.cancel();
                }
                next.clear();
            }
        }
    }

    private void run() {
        try (Closeable cleanup = () -> closeService(false)) {
            while (!stopping) {
                DirectorySnapshot current;
                try {
                    awaitQuietPeriod();
                    if (stopping) return;
                    current = scan();
                } catch (ClosedWatchServiceException e) {
                    // Only waiting and registering keys use our service. A
                    // listener throwing the same exception is still a failure.
                    if (stopping) return;
                    throw e;
                }
                var changes = previous.diff(current);
                previous = current;
                if (!changes.isEmpty()) dispatch(changes);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            if (!stopping) failure = new IOException("File watcher interrupted", e);
        } catch (IOException | RuntimeException | Error e) {
            failure = e;
        } finally {
            stopping = true;
        }
    }

    private void awaitQuietPeriod() throws InterruptedException {
        WatchKey key = waitForKey(true);
        while (key != null && !stopping) {
            // Each signal invalidates the baseline, even an OVERFLOW with no path.
            key.pollEvents();
            key.reset();
            if (debounce == 0 || stopping) return;
            key = waitForKey(false);
        }
    }

    private WatchKey waitForKey(boolean first) throws InterruptedException {
        synchronized (shutdown) {
            if (stopping) return null;
            waiting = true;
        }
        try {
            return first ? service.take() : service.poll(debounce, TimeUnit.NANOSECONDS);
        } finally {
            synchronized (shutdown) {
                waiting = false;
            }
        }
    }

    private void closeService(boolean explicitClose) throws IOException {
        synchronized (shutdown) {
            // Leave retries to the caller. An explicit close failure must not
            // be reported again as a failure of the worker on its way out.
            if (explicitClose) stopping = true;
            else if (stopping) return;
            if (closeStarted) return;
            closeStarted = true;
        }
        try {
            service.close();
        } catch (IOException | RuntimeException | Error e) {
            synchronized (shutdown) {
                closeStarted = false;
                // A failed close may have left take/poll blocked. Never
                // interrupt a scan or listener that has already started.
                if (waiting) worker.interrupt();
            }
            throw e;
        }
    }

    private void dispatch(FileChangeSet changes) throws IOException {
        if (!listeners.isEmpty()) {
            dispatch(FileChangeType.CREATE, changes.created());
            dispatch(FileChangeType.MODIFY, changes.modified());
            dispatch(FileChangeType.DELETE, changes.deleted());
        }
        for (var batch : batches) {
            if (stopping) return;
            batch.acceptOrThrow(changes);
        }
    }

    private void dispatch(FileChangeType type, Set<Path> paths) throws IOException {
        for (var key : paths) {
            var event = new FileChangeEvent(type, query.root().resolve(key));
            for (var listener : listeners) {
                if (stopping) return;
                listener.onChange(event);
            }
        }
    }

    /**
     * {@return whether monitoring is active and no stop has been requested}
     */
    public boolean isRunning() {
        return !stopping && worker.isAlive();
    }

    /**
     * {@return the cause of an abnormal termination, empty during normal operation and after a normal close}
     */
    public Optional<Throwable> failure() {
        return Optional.ofNullable(failure);
    }

    /**
     * Waits for the worker to exit. Rethrows the original callback or traversal
     * failure, including unchecked exceptions.
     *
     * @throws InterruptedException  if the waiting thread is interrupted
     * @throws IOException           if the worker failed with an I/O error
     * @throws IllegalStateException if called on the worker itself
     */
    public void await() throws InterruptedException, IOException {
        if (Thread.currentThread() == worker) throw new IllegalStateException("Watcher cannot await itself");
        worker.join();
        if (failure instanceof IOException e) throw e;
        if (failure instanceof RuntimeException e) throw e;
        if (failure instanceof Error e) throw e;
    }

    /**
     * Stops monitoring and waits for the worker without interrupting a running
     * callback. A listener may close its own watcher without waiting for itself.
     * If service cleanup fails, another close retries it.
     * Consult {@link #await()} or {@link #failure()} for failures on the worker.
     *
     * @throws IOException if closing the watch service fails
     */
    @Override
    public void close() throws IOException {
        try {
            closeService(true);
        } finally {
            if (Thread.currentThread() != worker) joinWorker();
        }
    }

    private void joinWorker() {
        boolean interrupted = false;
        while (worker.isAlive()) {
            try {
                worker.join();
            } catch (InterruptedException e) {
                interrupted = true;
            }
        }
        if (interrupted) Thread.currentThread().interrupt();
    }

    /**
     * Accumulates callbacks and configures independent watcher instances.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public static final class Builder {
        private FileQuery query;
        private SnapshotMode mode = SnapshotMode.METADATA;
        private long debounce = Duration.ofMillis(100).toNanos();
        private final List<FileChangeListener> listeners = new ArrayList<>();
        private final List<FailableConsumer<? super FileChangeSet, ? extends IOException>> batches = new ArrayList<>();

        private Builder() {
        }

        private FileQuery query() {
            if (query == null) throw new IllegalStateException("Set a directory before configuring the query");
            return query;
        }

        /**
         * Supplies the root for a new query. Set this before adding query filters.
         *
         * @param directory the watch root
         * @return this builder
         * @throws IllegalStateException if the builder already has a query
         */
        public Builder directory(Path directory) {
            if (query != null) throw new IllegalStateException("Query already configured");
            query = FileQuery.from(directory);
            return this;
        }

        /**
         * {@return this builder configured to descend into non-excluded subdirectories}
         */
        public Builder recursive() {
            query = query().recursive();
            return this;
        }

        /**
         * Adds a condition on the last path component.
         *
         * @param predicate the filename condition
         * @return this builder
         */
        public Builder filterName(Predicate<? super String> predicate) {
            query = query().filterName(predicate);
            return this;
        }

        /**
         * Selects the comparison policy for all scans.
         *
         * @param mode the policy
         * @return this builder
         */
        public Builder snapshotMode(SnapshotMode mode) {
            this.mode = requireNonNull(mode, "mode");
            return this;
        }

        /**
         * Sets the required quiet time since the last signal. Zero requests
         * an immediate rescan. A continuous burst can delay notification.
         *
         * @param delay the nonnegative quiet time
         * @return this builder
         * @throws IllegalArgumentException for negative delays
         * @throws ArithmeticException      if the delay overflows a nanosecond count
         */
        public Builder debounce(Duration delay) {
            if (delay.isNegative()) throw new IllegalArgumentException("Negative debounce interval");
            debounce = delay.toNanos();
            return this;
        }

        /**
         * Registers a callback for every changed path.
         *
         * @param listener the event callback
         * @return this builder
         */
        public Builder onChange(FileChangeListener listener) {
            listeners.add(requireNonNull(listener, "listener"));
            return this;
        }

        private Builder on(FileChangeType type, FileChangeListener listener) {
            requireNonNull(listener, "listener");
            return onChange(event -> {
                if (event.type() == type) listener.onChange(event);
            });
        }

        /**
         * Registers a callback for paths entering the selection.
         *
         * @param listener the event callback
         * @return this builder
         */
        public Builder onCreate(FileChangeListener listener) {
            return on(FileChangeType.CREATE, listener);
        }

        /**
         * Registers a callback for changes to existing entries.
         *
         * @param listener the event callback
         * @return this builder
         */
        public Builder onModify(FileChangeListener listener) {
            return on(FileChangeType.MODIFY, listener);
        }

        /**
         * Registers a callback for paths leaving the selection.
         *
         * @param listener the event callback
         * @return this builder
         */
        public Builder onDelete(FileChangeListener listener) {
            return on(FileChangeType.DELETE, listener);
        }

        /**
         * Registers a callback for nonempty changes after the individual events.
         *
         * @param listener the callback receiving relative path sets
         * @return this builder
         */
        public Builder onChanges(FailableConsumer<? super FileChangeSet, ? extends IOException> listener) {
            batches.add(requireNonNull(listener, "listener"));
            return this;
        }

        /**
         * Registers the initial tree, captures the baseline and starts a worker.
         *
         * @return an active caller-owned watcher
         * @throws IllegalStateException         if no query was supplied
         * @throws UnsupportedOperationException if the file system does not support watching
         * @throws IOException                   if creating the service or capturing the baseline fails
         */
        public FileWatcher start() throws IOException {
            var watcher = new FileWatcher(this);
            watcher.start();
            return watcher;
        }
    }
}
