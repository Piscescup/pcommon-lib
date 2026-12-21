package io.github.piscescup.pcommon.io.stream;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

import static java.util.Objects.requireNonNull;

/**
 * An {@link OutputStream} decorator that allows a consumer to close the view
 * without closing the underlying destination. The first call to {@link #close()}
 * detaches this view so further writes and flushes on it throw
 * {@link IOException}, and then flushes the original destination while leaving
 * it open for its owner.
 *
 * <p>Repeated calls to {@link #close()} are no-ops, even if the first close
 * threw an exception while flushing the underlying destination. Before closing,
 * writes and flushes delegate directly to the wrapped stream. Instances are not
 * thread-safe.
 *
 * <pre>{@code
 * try (var view = new CloseShieldOutputStream(destination)) {
 *     view.write(payload);
 * }
 * // destination was flushed, not closed, and remains writable by its owner
 * }</pre>
 *
 * @apiNote Use this wrapper when passing a caller-owned output stream to an
 * API or try-with-resources block that closes the stream it receives. See
 * {@link CloseShieldInputStream} for the input counterpart.
 * @implNote {@link #write(byte[], int, int)} forwards directly to the
 * underlying stream rather than inheriting {@link FilterOutputStream}'s
 * byte-by-byte loop. On {@link #close()}, the delegate field is replaced with a
 * closed {@link OutputStream#nullOutputStream()} before flushing the original
 * destination.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class CloseShieldOutputStream extends FilterOutputStream {
    private boolean closed;

    /**
     * Shields an output from a consumer that closes its resources.
     *
     * @param output the caller-owned destination
     */
    public CloseShieldOutputStream(OutputStream output) {
        super(requireNonNull(output, "output"));
    }

    @Override
    public void write(byte[] bytes, int offset, int length) throws IOException {
        out.write(bytes, offset, length);
    }

    @Override
    public void flush() throws IOException {
        if (closed) throw new IOException("Stream closed");
        out.flush();
    }

    @Override
    public void close() throws IOException {
        if (closed) return;
        closed = true;
        OutputStream original = out;
        out = OutputStream.nullOutputStream();
        out.close();
        original.flush();
    }
}
