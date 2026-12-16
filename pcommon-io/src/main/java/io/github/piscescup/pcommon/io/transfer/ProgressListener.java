package io.github.piscescup.pcommon.io.transfer;

import java.io.IOException;

/**
 * Receives progress after a successful write, or once for an empty input.
 * Throwing an exception stops the copy.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface ProgressListener {
    /**
     * Processes a progress update on the copying thread.
     *
     * @param progress the current transfer measurements
     * @throws IOException to stop copying
     */
    void onProgress(CopyProgress progress) throws IOException;
}
