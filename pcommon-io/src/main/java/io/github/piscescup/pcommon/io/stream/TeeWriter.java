package io.github.piscescup.pcommon.io.stream;

import java.io.FilterWriter;
import java.io.IOException;
import java.io.Writer;

import static java.util.Objects.requireNonNull;

/**
 * A {@link Writer} decorator that mirrors every write to a primary destination
 * first and then to a secondary {@link Writer} branch.
 *
 * <p>Writes are not atomic across the two destinations: if writing to the
 * primary writer throws, the branch is not written; if writing to the branch
 * throws, the primary writer has already received the characters, which may
 * leave the two destinations out of sync.
 *
 * <p>{@link #flush()} attempts to flush both the primary writer and the branch.
 * {@link #close()} is idempotent and attempts to close both writers. For both
 * {@code flush()} and {@code close()}, if both writers fail with
 * {@link IOException}, {@link RuntimeException}, or {@link Error}, the first
 * failure is propagated and any distinct second failure is added as a
 * suppressed exception. Calling write or flush after closing throws
 * {@link IOException}. Instances are not thread-safe.
 *
 * <pre>{@code
 * try (var tee = new TeeWriter(primary, auditLog)) {
 *     tee.write("hello");
 *     tee.flush();
 * }
 * }</pre>
 *
 * @apiNote See {@link TeeReader} and {@link TeeOutputStream} for related tees.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class TeeWriter extends FilterWriter {
    private final Writer branch;
    private boolean closed;

    /**
     * Connects two character destinations.
     *
     * @param writer the primary destination
     * @param branch the secondary destination
     */
    public TeeWriter(Writer writer, Writer branch) {
        super(requireNonNull(writer, "writer"));
        this.branch = requireNonNull(branch, "branch");
    }

    @Override
    public void write(int value) throws IOException {
        ensureOpen();
        out.write(value);
        branch.write(value);
    }

    @Override
    public void write(char[] buffer, int offset, int length) throws IOException {
        ensureOpen();
        out.write(buffer, offset, length);
        branch.write(buffer, offset, length);
    }

    @Override
    public void write(String text, int offset, int length) throws IOException {
        ensureOpen();
        out.write(text, offset, length);
        branch.write(text, offset, length);
    }

    @Override
    public void flush() throws IOException {
        ensureOpen();
        TeeSupport.runBoth(out::flush, branch::flush);
    }

    private void ensureOpen() throws IOException {
        if (closed) throw new IOException("Writer closed");
    }

    @Override
    public void close() throws IOException {
        if (closed) return;
        closed = true;
        TeeSupport.runBoth(out::close, branch::close);
    }
}
