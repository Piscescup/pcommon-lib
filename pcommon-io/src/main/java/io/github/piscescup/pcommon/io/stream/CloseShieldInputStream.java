package io.github.piscescup.pcommon.io.stream;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

import static java.util.Objects.requireNonNull;

/**
 * An {@link InputStream} decorator that allows a consumer to close the view
 * without closing the underlying source. Calling {@link #close()} detaches the
 * view from the caller-owned stream so that subsequent reads, skips, and
 * {@code available()} calls on this view fail with {@link IOException}, while
 * the original source remains open and usable.
 *
 * <p>Before closing, all read, skip, availability, mark, and reset operations
 * delegate directly to the wrapped stream. Repeated calls to {@link #close()}
 * are safe and have no effect on the original source. Instances are not
 * thread-safe.
 *
 * <pre>{@code
 * byte[] header;
 * try (var view = new CloseShieldInputStream(source)) {
 *     header = view.readNBytes(4);
 * }
 * // source remains open for subsequent reads by its owner
 * }</pre>
 *
 * @apiNote Use this wrapper when passing a shared or caller-owned input stream
 * to an API or try-with-resources block that closes the stream it receives.
 * See {@link CloseShieldOutputStream} for the output counterpart.
 * @implNote {@link #close()} replaces the delegate field with a closed
 * {@link InputStream#nullInputStream()}.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class CloseShieldInputStream extends FilterInputStream {
    /**
     * Shields an input from a consumer that closes its resources.
     *
     * @param input the caller-owned source
     */
    public CloseShieldInputStream(InputStream input) {
        super(requireNonNull(input, "input"));
    }

    @Override
    public void close() throws IOException {
        in = InputStream.nullInputStream();
        in.close();
    }
}
