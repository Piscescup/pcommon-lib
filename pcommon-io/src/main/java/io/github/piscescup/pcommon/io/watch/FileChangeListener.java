package io.github.piscescup.pcommon.io.watch;

import java.io.IOException;

/**
 * Functional callback that handles an individual {@link FileChangeEvent} on a
 * {@link FileWatcher}'s virtual worker thread.
 *
 * <p>For each scan cycle with changes, {@link FileWatcher} dispatches events in
 * {@link FileChangeType#CREATE}, {@link FileChangeType#MODIFY}, and
 * {@link FileChangeType#DELETE} groups before invoking batch callbacks
 * registered with
 * {@link FileWatcher.Builder#onChanges(io.github.piscescup.pcommon.function.failable.FailableConsumer)}.
 * Throwing an {@link IOException} (or an unchecked exception or error) stops
 * monitoring and records the failure for {@link FileWatcher#failure()} and
 * {@link FileWatcher#await()}.
 *
 * <p>A single watcher invokes its listeners sequentially on one worker thread;
 * implementations shared across multiple watchers must be thread-safe.
 *
 * <pre>{@code
 * FileChangeListener listener = event -> {
 *     if (event.type() == FileChangeType.MODIFY) {
 *         System.out.println("Updated: " + event.path());
 *     }
 * };
 * try (var watcher = FileWatcher.builder().directory(dir).onChange(listener).start()) {
 *     // wait or perform work
 * }
 * }</pre>
 *
 * @see FileChangeEvent
 * @see FileWatcher
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface FileChangeListener {
    /**
     * Handles a change. A failure stops monitoring and is reported by
     * {@link FileWatcher#await()}.
     *
     * @param event the observed change
     * @throws IOException if processing fails
     */
    void onChange(FileChangeEvent event) throws IOException;
}
