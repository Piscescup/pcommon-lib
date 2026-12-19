package io.github.piscescup.pcommon.io.stream;

import java.io.IOException;

/**
 * Callback interface for receiving synchronous lifecycle and data events from
 * an {@link ObservableInputStream}. All methods have default no-op
 * implementations so observers may override only the events they need.
 *
 * <p>Events are delivered synchronously in observer registration order on the
 * thread operating the stream. Skipped bytes do not trigger
 * {@link #onRead(byte[], int, int)}, and bytes reread after a successful reset
 * trigger new read events. The buffer passed to
 * {@link #onRead(byte[], int, int)} is shared across observers and borrowed
 * only for the duration of the callback; implementations must not modify it and
 * must copy the slice if retaining it.
 *
 * <p>{@link #onError(IOException)} is notified when the underlying stream
 * throws {@link IOException} during read, skip, availability, reset, or close
 * operations; failures thrown by observers themselves do not trigger
 * {@code onError}. When an observer throws {@link IOException} or
 * {@link RuntimeException}, remaining observers are still notified and later
 * failures are added as suppressed exceptions on the first failure (or on the
 * original source exception during {@code onError} and close).
 *
 * <p>Callbacks must not read from or close the owning
 * {@link ObservableInputStream} reentrantly. Thread safety depends on the
 * implementation and how the owning stream is used.
 *
 * <pre>{@code
 * long[] total = {0};
 * InputStreamObserver counter = new InputStreamObserver() {
 *     @Override
 *     public void onRead(byte[] buffer, int offset, int length) {
 *         total[0] += length;
 *     }
 * };
 * try (var input = ObservableInputStream.builder(source).observe(counter).build()) {
 *     input.readAllBytes();
 * }
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public interface InputStreamObserver {
    /**
     * Receives a nonempty slice of bytes just read. The buffer is borrowed
     * for this call only. Do not modify it. Copy the slice to retain it.
     *
     * @param buffer the read buffer
     * @param offset the first byte of the slice
     * @param length the number of bytes read
     * @throws IOException if processing fails
     */
    default void onRead(byte[] buffer, int offset, int length) throws IOException {
    }

    /**
     * Called on the first read that detects EOF and again if a successful
     * reset is followed by another EOF. Early close does not signal EOF.
     *
     * @throws IOException if processing fails
     */
    default void onComplete() throws IOException {
    }

    /**
     * Observes an I/O error from the underlying stream. Callback failures
     * are suppressed on the original exception.
     *
     * @param failure the source exception
     * @throws IOException if handling the failure also fails
     */
    default void onError(IOException failure) throws IOException {
    }

    /**
     * Called once after the underlying close attempt, even on failure.
     *
     * @throws IOException if processing fails
     */
    default void onClose() throws IOException {
    }
}
