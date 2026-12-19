package io.github.piscescup.pcommon.io.stream;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import static java.util.Objects.requireNonNull;

/**
 * An {@link InputStream} decorator that copies every byte returned by
 * {@link #read()} and {@link #read(byte[], int, int)} to a secondary
 * {@link OutputStream} branch. Bytes skipped via
 * {@link FilterInputStream#skip(long)} are not copied, and bytes reread after a
 * reset are copied again.
 *
 * <p>Because bytes are written to the branch after being read from the source,
 * a failure when writing to the branch occurs after those bytes have already
 * been consumed from the underlying input. This class never flushes the branch.
 *
 * <p>{@link #close()} is idempotent and attempts to close the primary input
 * first and then the branch even if closing the input fails. If both fail
 * with {@link IOException}, {@link RuntimeException}, or {@link Error}, the
 * first failure is propagated and any distinct second failure is added as a
 * suppressed exception. Instances are not thread-safe.
 *
 * <pre>{@code
 * try (var tee = new TeeInputStream(source, copy)) {
 *     byte[] data = tee.readAllBytes();
 * }
 * }</pre>
 *
 * @apiNote {@link #read()} and {@link #read(byte[], int, int)} throw
 * {@link IOException} after {@link #close()}; {@code skip}, {@code available},
 * {@code mark}, and {@code reset} are inherited directly from
 * {@link FilterInputStream} and do not check the closed state. See
 * {@link TeeOutputStream} and {@link TeeReader} for related stream tees.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class TeeInputStream extends FilterInputStream {
    private final OutputStream branch;
    private boolean closed;

    /**
     * Connects the source to a second destination.
     *
     * @param input  the source
     * @param branch the destination for the copied bytes
     */
    public TeeInputStream(InputStream input, OutputStream branch) {
        super(requireNonNull(input, "input"));
        this.branch = requireNonNull(branch, "branch");
    }

    @Override
    public int read() throws IOException {
        ensureOpen();
        int value = in.read();
        if (value >= 0) branch.write(value);
        return value;
    }

    @Override
    public int read(byte[] bytes, int offset, int length) throws IOException {
        ensureOpen();
        int n = in.read(bytes, offset, length);
        if (n > 0) branch.write(bytes, offset, n);
        return n;
    }

    private void ensureOpen() throws IOException {
        if (closed) throw new IOException("Stream closed");
    }

    @Override
    public void close() throws IOException {
        if (closed) return;
        closed = true;
        TeeSupport.runBoth(in::close, branch::close);
    }
}
