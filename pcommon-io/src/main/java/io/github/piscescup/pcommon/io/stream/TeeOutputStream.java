package io.github.piscescup.pcommon.io.stream;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

import static java.util.Objects.requireNonNull;

/**
 * An {@link OutputStream} decorator that mirrors every write to a primary
 * destination first and then to a secondary {@link OutputStream} branch.
 *
 * <p>Writes are not atomic across the two destinations: if writing to the
 * primary stream throws, the branch is not written; if writing to the branch
 * throws, the primary stream has already received the bytes, which may leave
 * the two destinations out of sync.
 *
 * <p>{@link #flush()} attempts to flush both the primary stream and the branch.
 * {@link #close()} is idempotent and attempts to close both streams without
 * issuing an explicit {@code flush()} first. For both {@code flush()} and
 * {@code close()}, if both streams fail with {@link IOException},
 * {@link RuntimeException}, or {@link Error}, the first failure is propagated
 * and any distinct second failure is added as a suppressed exception. Calling
 * write or flush after closing throws {@link IOException}. Instances are not
 * thread-safe.
 *
 * <pre>{@code
 * try (var tee = new TeeOutputStream(primary, auditCopy)) {
 *     source.transferTo(tee);
 *     tee.flush();
 * }
 * }</pre>
 *
 * @apiNote See {@link TeeInputStream} and {@link TeeWriter} for related tees.
 * @implNote {@link #write(byte[], int, int)} forwards directly to both
 * streams rather than inheriting {@link FilterOutputStream}'s byte-by-byte
 * loop.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class TeeOutputStream extends FilterOutputStream {
    private final OutputStream branch;
    private boolean closed;

    /**
     * Connects two destinations.
     *
     * @param output the primary destination
     * @param branch the second destination
     */
    public TeeOutputStream(OutputStream output, OutputStream branch) {
        super(requireNonNull(output, "output"));
        this.branch = requireNonNull(branch, "branch");
    }

    @Override
    public void write(int value) throws IOException {
        ensureOpen();
        out.write(value);
        branch.write(value);
    }

    @Override
    public void write(byte[] bytes, int offset, int length) throws IOException {
        ensureOpen();
        out.write(bytes, offset, length);
        branch.write(bytes, offset, length);
    }

    @Override
    public void flush() throws IOException {
        ensureOpen();
        TeeSupport.runBoth(out::flush, branch::flush);
    }

    private void ensureOpen() throws IOException {
        if (closed) throw new IOException("Stream closed");
    }

    @Override
    public void close() throws IOException {
        if (closed) return;
        closed = true;
        TeeSupport.runBoth(out::close, branch::close);
    }
}
