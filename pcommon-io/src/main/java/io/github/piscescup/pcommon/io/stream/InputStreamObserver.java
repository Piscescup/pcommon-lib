package io.github.piscescup.pcommon.io.stream;

import java.io.IOException;

/**
 * Synchronous callbacks from an {@link ObservableInputStream}. All methods
 * are optional. A callback must not read or close the stream reentrantly.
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
