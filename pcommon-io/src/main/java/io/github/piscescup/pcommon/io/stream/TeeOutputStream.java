package io.github.piscescup.pcommon.io.stream;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

import static java.util.Objects.requireNonNull;

/**
 * Writes to the primary stream first and then to the branch. A failed write
 * can leave the streams out of sync. Flushing and closing attempt both
 * streams, preserving the first failure.
 *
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
