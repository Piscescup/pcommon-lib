package io.github.piscescup.pcommon.io.watch;

import java.io.IOException;

/**
 * Handles an individual change on a watcher's worker thread.
 *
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
