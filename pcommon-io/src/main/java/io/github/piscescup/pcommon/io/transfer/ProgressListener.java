package io.github.piscescup.pcommon.io.transfer;

import java.io.IOException;

/**
 * Functional callback notified of progress during a byte-transfer operation.
 *
 * <p>The listener is invoked synchronously on the copying thread after each
 * successful chunk write, or once with zero transferred bytes for an empty
 * input. Throwing an {@link IOException} stops the transfer: for stream copies
 * via {@link io.github.piscescup.pcommon.io.IOUtils}, previously written bytes
 * remain in the destination stream; for file copies via
 * {@link io.github.piscescup.pcommon.io.FileUtils}, the staged sibling file is
 * discarded.
 *
 * <p>When a {@link CopyOptions} instance holding this listener is shared across
 * concurrent transfers, the listener implementation must be thread-safe. Time
 * spent in {@link #onProgress(CopyProgress)} counts toward
 * {@link CopyProgress#elapsed()} and {@link CopyResult#elapsed()}.
 *
 * <pre>{@code
 * ProgressListener listener = progress ->
 *     System.out.println("Copied " + progress.transferred());
 * CopyOptions options = CopyOptions.builder().onProgress(listener).build();
 * }</pre>
 *
 * @see CopyOptions
 * @see CopyProgress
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
